"""Test-only ELM + two ECU fixture. Bind exclusively to loopback."""
import socket,sys,socketserver,struct,time,os
def frame(data,ecu='7E8'):
    b=bytes.fromhex(data)
    if len(b)<=7:return ecu+' '+bytes([len(b)]).hex()+' '+b.hex(' ')
    body=[struct.pack('>H',0x1000|len(b))+b[:6]]
    for i in range(6,len(b),7):body.append(bytes([0x20+((i-6)//7+1)%16])+b[i:i+7])
    return '\r'.join(ecu+' '+x.hex(' ') for x in body)
def mask(base,items):
    return sum(1<<(32-i+base) for i in items if 0<i-base<=32).to_bytes(4,'big').hex()
def answer(cmd,cleared):
    t=time.monotonic()
    fields={1:'8207E500' if not cleared else '0007E500',3:'0200',4:'72',5:'7B',6:'88',7:'7C',8:'7E',9:'89',11:'36',12:'0000' if '--stopped' in sys.argv else '%04X'%(3200+int(t*750)%10000),13:'00' if '--stopped' in sys.argv else '%02X'%(20+int(t)%60),14:'9C',15:'44',16:'01C8',17:'23',20:'6980',31:'0135',32:'',33:'0700',36:'81007000',44:'30',45:'83',47:'A7',49:'0261',51:'63',60:'2D10',64:'',65:'0007E500',66:'36B0',68:'8000',70:'41',78:'0018',92:'7F',94:'0040'}
    r={'ATI':'ELM327 v1.5','ATZ':'ELM327 v1.5','ATDP':'ISO 15765-4 (CAN 11/500)','ATDPN':'A6','STI':'?','ATRV':'13.9V','0902':frame('490201'+b'TESTCAR00FXZ12345'.hex()),'0904':frame('490401'+b'TEST-ID'.hex()),'0906':frame('49060101020304'),'090A':frame('490A01'+b'TEST ECU'.hex()),'03':frame('4300' if cleared else '430201130401'),'07':frame('47010302'),'0A':frame('4A010420'),'04':frame('44'),'020200':frame('4202000113'),'020000':frame('420000'+mask(0,[5,12,13])),'0600':frame('460080000000'),'0601':frame('46010101006300300090'),'1902FF':frame('5902FF12345609'),'22F190':frame('62F190'+b'TESTCAR00FXZ12345'.hex()),'22F111':frame('62F111FFFE')}
    if cmd in r:return r[cmd]
    if cmd.startswith('AT'):return 'OK'
    if cmd.startswith(('01','02')):
        p=int(cmd[2:4],16)
        if p%32==0 and p<=64:
            return frame('41'+cmd[2:4]+mask(p,fields))+('\r'+frame('410000080000','7E9') if p==0 else '')
        if p in fields:
            return frame(('42'+cmd[2:4]+'00' if cmd[:2]=='02' else '41'+cmd[2:4])+fields[p])+('\r'+frame('410C0FA0','7E9') if cmd=='010C' else '')
    return 'NO DATA'
class Handler(socketserver.StreamRequestHandler):
    def handle(self):
        self.request.setsockopt(socket.IPPROTO_TCP,socket.TCP_NODELAY,1)
        buf=b'';cleared=False
        while True:
            x=self.rfile.read(1)
            if not x:return
            if x!=b'\r':buf+=x;continue
            cmd=buf.decode().strip();buf=b''
            if '--trace' in sys.argv:print(cmd,flush=True)
            if cmd=='22FFFF':return
            if cmd=='22FFFE':time.sleep(2);return
            reply=answer(cmd,cleared)
            if cmd=='04':cleared=True
            if cmd=='22FFFD':reply='CAN ERROR'
            blob=('\r'+reply.upper()+'\r>').encode()
            self.wfile.write(blob[:3]);self.wfile.write(blob[3:])
class Server(socketserver.ThreadingTCPServer):
    allow_reuse_address=True
    daemon_threads=True
with Server(('127.0.0.1',int(sys.argv[1])),Handler) as server:
    print(server.server_address[1],flush=True)
    server.serve_forever()


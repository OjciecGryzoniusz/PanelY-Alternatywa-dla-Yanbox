package pl.calisil.panel;

import java.util.*;

/** One pass over four priority requests and one slower request. Rebuilt only after a configuration change. */
final class Poller {
    final Map<String,List<Pids.Def>> byCmd=new LinkedHashMap<>();
    final List<String> fast=new ArrayList<>(),slow=new ArrayList<>();
    final Map<String,Long> cooldown=new HashMap<>();
    int a,b,count;
    Poller(Map<String,Pids.Def> defs,Set<Integer> mask,Collection<String> priority,boolean all){
        Set<String> keys=new LinkedHashSet<>(priority);
        for(String key:priority){
            switch(key){
                case "BOOST": Collections.addAll(keys,"0B","33");break;
                case "TORQUE":case "KW": Collections.addAll(keys,"62","63","0C");break;
                case "TRIP":keys.add("0D");break;
                case "RANGE":keys.add("2F"); // fall through
                case "NOW":case "AVG":case "USED":Collections.addAll(keys,"0D","5E","10","24","34");break;
                case "AFR":case "RATE":Collections.addAll(keys,"10","24","34");break;
            }
        }
        for(Pids.Def d:defs.values()){
            boolean chosen=keys.contains(d.id),custom=d.id.startsWith("X");
            if(d.size==0&&!d.id.equals("ATRV"))continue;
            if(!custom&&!d.id.equals("ATRV")&&!mask.contains(Integer.parseInt(d.cmd.substring(2),16)))continue;
            if(!chosen&&(!all||custom))continue;
            byCmd.computeIfAbsent(d.cmd,k->new ArrayList<>()).add(d);
            if(chosen&&!fast.contains(d.cmd))fast.add(d.cmd);
        }
        for(String k:byCmd.keySet())if(!fast.contains(k))slow.add(k);
    }
    void missed(String cmd,long now){cooldown.put(cmd,now+15000);}
    String next(long now){
        for(int i=0;i<5*(fast.size()+slow.size());i++){
            boolean low=fast.isEmpty()||!slow.isEmpty()&&++count%5==0;
            String k=low?slow.get(b++%slow.size()):fast.get(a++%fast.size());
            if(cooldown.getOrDefault(k,0L)<=now)return k;
        }
        return null;
    }
}

package pl.calisil.panel;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
import java.util.*;

public final class ObdFiles extends ContentProvider {
    static final String AUTHORITY="pl.calisil.panel.obd.files";
    static File folder(Context c){return new File(c.getCacheDir(),"reports");}
    static File build(Context c,Records.Item item,int type)throws IOException{
        File dir=folder(c);
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Brak miejsca na eksport");
        File[] list=dir.listFiles();
        if(list!=null)for(File f:list)if(f.lastModified()<System.currentTimeMillis()-86400000L)f.delete();
        File file=new File(dir,"PanelY-"+UUID.randomUUID()+"."+Export.types[type].toLowerCase(Locale.ROOT));
        Export.write(c,item,type,new FileOutputStream(file));return file;
    }
    @Override public boolean onCreate(){return true;}
    File resolve(Uri uri){
        String name=uri.getLastPathSegment();
        if(!AUTHORITY.equals(uri.getAuthority())||uri.getPathSegments().size()!=1||name==null||!name.matches("PanelY-[a-f0-9-]{36}\\.(csv|json|pdf)"))throw new SecurityException();
        return new File(folder(getContext()),name);
    }
    @Override public String getType(Uri uri){
        String name=resolve(uri).getName();return Export.mime[name.endsWith(".csv")?0:name.endsWith(".json")?1:2];
    }
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        if(!mode.equals("r"))throw new FileNotFoundException();
        return ParcelFileDescriptor.open(resolve(uri),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public Cursor query(Uri uri,String[] keys,String s,String[] args,String order){
        File f=resolve(uri);if(keys==null)keys=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        MatrixCursor c=new MatrixCursor(keys);MatrixCursor.RowBuilder row=c.newRow();
        for(String k:keys)row.add(k.equals(OpenableColumns.SIZE)?(Object)f.length():k.equals(OpenableColumns.DISPLAY_NAME)?f.getName():null);
        return c;
    }
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String k,String[] a){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String k,String[] a){throw new UnsupportedOperationException();}
}

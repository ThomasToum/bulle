package fr.bulle.dictee;

import android.content.Context;
import android.media.*;
import java.util.Arrays;
import java.io.*;
import java.util.zip.GZIPInputStream;

final class Record {
    static final int RATE=16000;
    volatile boolean stop, cancel;
    volatile int level;
    private final boolean auto;
    Record(boolean auto) { this.auto=auto; }

    private static String model(Context c, String name) throws IOException {
        File dir = c.getNoBackupFilesDir();
        File file = new File(dir,"v1-"+name);
        if (!file.isFile()) {
            File tmp = File.createTempFile("modele", ".tmp", dir);
            try {
                try (InputStream in = new GZIPInputStream(c.getAssets().open(name+".gz"));
                     OutputStream out = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[65536];
                    for (int n; (n=in.read(buf))!=-1;) out.write(buf,0,n);
                }
                if (!tmp.renameTo(file)) throw new IOException();
            } finally { tmp.delete(); }
        }
        return file.getPath();
    }

    private int capture(short[] pcm) throws IOException {
        int min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (min<=0) throw new IOException();
        AudioRecord mic = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min*2, 16384));
        int pos=0, voice=0, quiet=0;
        try {
            if (cancel || stop) return 0;
            if (mic.getState()!=AudioRecord.STATE_INITIALIZED) throw new IOException();
            mic.startRecording();
            if (mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING) throw new IOException();
            while (!stop && !cancel && pos<pcm.length) {
                int n=mic.read(pcm,pos,Math.min(800,pcm.length-pos));
                if (n<=0) throw new IOException();
                long energy=0;
                for (int i=pos;i<pos+n;i++) energy+=(long)pcm[i]*pcm[i];
                level=(int)Math.sqrt(energy/n);
                if (level>320) { voice+=n; quiet=0; } else quiet+=n;
                pos+=n;
                if (auto && voice>RATE/5 && quiet>=RATE*2) break;
            }
        } finally {
            mic.release();
        }
        return pos;
    }

    String run(Context c, Runnable processing) throws Exception {
        short[] pcm = new short[60*RATE];
        try {
            int n=capture(pcm);
            if (cancel || n<RATE/5) return "";
            processing.run();
            String asr=model(c,"fr-de.tzf"), vad=model(c,"silero_vad.onnx");
            if (cancel) return "";
            return Engine.transcript(Engine.decode(asr,vad,pcm,n));
        } finally { Arrays.fill(pcm,(short)0); }
    }
}

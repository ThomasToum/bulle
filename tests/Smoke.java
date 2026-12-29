package fr.bulle.dictee;
import java.nio.*;
import java.nio.file.*;
import java.util.Arrays;

public class Smoke {
    public static void main(String[] args) throws Exception {
        byte[] raw=Files.readAllBytes(Paths.get(args[2]));
        short[] pcm = new short[raw.length/2];
        ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm);
        String sms=Engine.transcript(Engine.decode(args[0],args[1],pcm,pcm.length));
        System.out.println(sms);
        if (!sms.toLowerCase().contains("train") || !sms.contains("minutes")) throw new AssertionError();
        Arrays.fill(pcm,(short)0);
        if (!Engine.transcript(Engine.decode(args[0],args[1],pcm,pcm.length)).isEmpty()) throw new AssertionError();
        if (Engine.decode(args[0],args[1],pcm,pcm.length+1)!=null) throw new AssertionError();
        System.out.println("OK — français, silence et limites du tampon");
    }
}

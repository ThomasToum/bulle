package fr.bulle.dictee;
public class RulesTest {
    private static final String SAM="com.samsung.android.honeyboard/.service.HoneyBoardService";
    static boolean ok(String ime,int height,int type) {return Rules.allow(ime,height,80,true,true,true,type);}
    public static void main(String[] args) {
        assert ok(SAM,800,0x20001);
        assert ok("com.sec.android.inputmethod/.Samsung",500,1);
        assert !ok("com.google.android.inputmethod.latin/.Whatever",500,1);
        assert !ok("com.samsung.android.honeyboard.fake/.Whatever",500,1);
        assert !ok(null,500,1);
        assert !ok(SAM,0,1);
        assert !ok(SAM,20,1);
        for (int type:new int[]{0,2,3,0x81,0x91,0xE1,0xA0081,0x12}) assert !ok(SAM,400,type);
        assert !Rules.allow(SAM,600,80,false,true,true,1);
        assert !Rules.allow(SAM,600,80,true,false,true,1);
        assert !Rules.allow(SAM,600,80,true,true,false,1);
        assert Rules.spacing("Bonjour.","","").equals("Bonjour.");
        assert Rules.spacing("Oui.","s","a").equals(" Oui. ");
        assert Rules.spacing("Test"," ",".").equals("Test");
        System.out.println("OK — clavier, verrouillage, permissions, mots de passe et espaces");
    }
}

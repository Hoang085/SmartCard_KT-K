package bai1;

import javacard.framework.*;

// Package AID: "EMPB1PKG", applet AID: "EMPB1APP1" (ASCII)
// APDU: CLA=80 INS=01 P1=00 P2=00 Lc=<length> Data=<string> Le=00
public class Bai1Applet extends Applet {
    private static final byte CLA_EMP = (byte) 0x80;
    private static final byte INS_ECHO = (byte) 0x01;

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new Bai1Applet().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
    }

    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }
        byte[] buf = apdu.getBuffer();
        if (buf[ISO7816.OFFSET_CLA] != CLA_EMP) {
            ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);
        }
        switch (buf[ISO7816.OFFSET_INS]) {
        case INS_ECHO:
            short len = apdu.setIncomingAndReceive();
            apdu.setOutgoingAndSend(ISO7816.OFFSET_CDATA, len);
            break;
        default:
            ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }
}

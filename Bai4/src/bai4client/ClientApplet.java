package bai4client;

import bai4host.LuongInterface;
import javacard.framework.*;

/*
 * Package AID: "EMPCLI40", applet AID: "EMPCLI401"
 * APDU: CLA=80 INS=01 P1=maNV P2=00 Le=01
 *   90 00 : success, 1 data byte = salary in million VND
 *   6A 83 : maNV does not exist
 *   69 85 : server applet is not installed or refuses access
 */
public class ClientApplet extends Applet {
    private static final byte CLA_EMP = (byte) 0x80;
    private static final byte INS_XEM_LUONG = (byte) 0x01;

    private static final byte[] HOST_AID = { 'E', 'M', 'P', 'H', 'O', 'S', 'T', '4', '1' };

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new ClientApplet().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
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
        case INS_XEM_LUONG:
            if (buf[ISO7816.OFFSET_P2] != 0) {
                ISOException.throwIt(ISO7816.SW_INCORRECT_P1P2);
            }
            buf[0] = getHost().xemLuong(buf[ISO7816.OFFSET_P1]);
            apdu.setOutgoingAndSend((short) 0, (short) 1);
            break;
        default:
            ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private LuongInterface getHost() {
        AID hostAID = JCSystem.lookupAID(HOST_AID, (short) 0, (byte) HOST_AID.length);
        if (hostAID == null) {
            ISOException.throwIt(ISO7816.SW_CONDITIONS_NOT_SATISFIED);
        }
        Shareable sio = JCSystem.getAppletShareableInterfaceObject(hostAID, (byte) 0);
        if (sio == null) {
            ISOException.throwIt(ISO7816.SW_CONDITIONS_NOT_SATISFIED);
        }
        return (LuongInterface) sio;
    }
}

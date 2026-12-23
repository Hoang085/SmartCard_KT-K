package bai3;

import javacard.framework.*;

/*
 * Package AID: "EMPCARD0", applet AID: "EMPCARD01" = 45 4D 50 43 41 52 44 30 31
 * APDU (CLA=80):
 *   INS=01 INPUT : P1 = field (1 maNV, 2 hoTen, 3 phongBan, 4 ngayVaoLam), Data = value.
 *   INS=02 PRINT : P1 = menu (1 maNV, 2 hoTen, 3 phongBan, 4 all fields separated by '|').
 */
public class Bai3Applet extends Applet {
    private static final byte CLA_EMP = (byte) 0x80;
    private static final byte INS_INPUT = (byte) 0x01;
    private static final byte INS_PRINT = (byte) 0x02;

    private static final byte FIELD_ID = (byte) 0;
    private static final byte FIELD_NAME = (byte) 1;
    private static final byte FIELD_DEPT = (byte) 2;
    private static final byte FIELD_COUNT = (byte) 4;
    private static final short RECORD_SIZE = (short) 61; // 1 length byte + max 60 bytes of data
    private static final byte SEPARATOR = (byte) '|';

    private static final byte[] DEFAULT_ID = { 'C', 'T', '0', '7', '0', '3', '2', '0' };

    // Persistent storage, record i = [length][data]
    private byte[] info;

    private Bai3Applet() {
        info = new byte[(short) (FIELD_COUNT * RECORD_SIZE)];
        info[0] = (byte) DEFAULT_ID.length;
        Util.arrayCopy(DEFAULT_ID, (short) 0, info, (short) 1, (short) DEFAULT_ID.length);
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new Bai3Applet().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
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
        case INS_INPUT:
            input(apdu);
            break;
        case INS_PRINT:
            print(apdu);
            break;
        default:
            ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void input(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        short len = apdu.setIncomingAndReceive();
        byte field = (byte) (buf[ISO7816.OFFSET_P1] - 1);
        if (field < 0 || field >= FIELD_COUNT) {
            ISOException.throwIt(ISO7816.SW_INCORRECT_P1P2);
        }
        if (len == 0 || len >= RECORD_SIZE) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }
        short offset = (short) (field * RECORD_SIZE);
        // Length and data must change together even if the card loses power
        JCSystem.beginTransaction();
        info[offset] = (byte) len;
        Util.arrayCopy(buf, ISO7816.OFFSET_CDATA, info, (short) (offset + 1), len);
        JCSystem.commitTransaction();
    }

    private void print(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        short len = 0;
        switch (buf[ISO7816.OFFSET_P1]) {
        case 1:
            len = copyField(FIELD_ID, buf, (short) 0);
            break;
        case 2:
            len = copyField(FIELD_NAME, buf, (short) 0);
            break;
        case 3:
            len = copyField(FIELD_DEPT, buf, (short) 0);
            break;
        case 4:
            for (byte i = 0; i < FIELD_COUNT; i++) {
                if (i > 0) {
                    buf[len++] = SEPARATOR;
                }
                len = copyField(i, buf, len);
            }
            break;
        default:
            ISOException.throwIt(ISO7816.SW_INCORRECT_P1P2);
        }
        apdu.setOutgoingAndSend((short) 0, len);
    }

    private short copyField(byte field, byte[] dest, short destOffset) {
        short offset = (short) (field * RECORD_SIZE);
        return Util.arrayCopyNonAtomic(info, (short) (offset + 1), dest, destOffset, info[offset]);
    }
}

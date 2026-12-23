package bai2;

import javacard.framework.*;

/*
 * Package AID: "EMPB2PKG", applet AID: "EMPB2APP1"
 * APDU (CLA=80):
 *   INS=01 INPUT : P1 = field (3 phongBan, 4 ngayVaoLam), Data = value.
 *                  maNV and hoTenNV are fixed in the applet and are put into tempBuffer
 *                  before the first input. Each value is stored as [length][value].
 *   INS=02 VIEW  : returns the content of tempBuffer.
 *   INS=03 CLEAR : the user has finished sending, wipe tempBuffer.
 *
 * Cau b) Vi sao khong nen dung new byte[...] trong process()?
 *   - Mang tao bang "new" nam trong EEPROM (bo nho lau dai), khong phai RAM: ghi cham
 *     va so lan ghi co han.
 *   - process() chay moi khi co lenh APDU, nen moi lenh lai cap phat them mot mang moi.
 *     Java Card thuong khong tu dong don rac, bo nho se day dan va bao loi
 *     SystemException.NO_RESOURCE.
 *   - Du lieu tam van con trong EEPROM sau khi mat dien.
 *   Nen khai bao tempBuffer la truong cua lop, cap phat MOT LAN trong constructor
 *   (duoc goi tu install()), dung bo nho tam (transient, nam trong RAM) bang
 *   JCSystem.makeTransientByteArray(size, JCSystem.CLEAR_ON_DESELECT).
 *   CLEAR_ON_DESELECT: tu xoa ve 0 khi bo chon applet hoac reset the.
 *   CLEAR_ON_RESET   : chi tu xoa khi reset the.
 */
public class Bai2Applet extends Applet {
    private static final byte CLA_EMP = (byte) 0x80;
    private static final byte INS_INPUT = (byte) 0x01;
    private static final byte INS_VIEW = (byte) 0x02;
    private static final byte INS_CLEAR = (byte) 0x03;

    private static final byte FIELD_COUNT = (byte) 4;
    private static final short BUFFER_SIZE = (short) 200;

    private static final byte[] MA_NV = { 'C', 'T', '0', '7', '0', '3', '2', '0' };
    private static final byte[] HO_TEN_NV = { 'M', 'a', 'i', ' ', 'V', 'i', 'e', 't', ' ', 'H', 'o', 'a', 'n', 'g' };

    private byte[] tempBuffer;
    private short[] state;

    private Bai2Applet() {
        tempBuffer = JCSystem.makeTransientByteArray(BUFFER_SIZE, JCSystem.CLEAR_ON_DESELECT);
        state = JCSystem.makeTransientShortArray((short) 2, JCSystem.CLEAR_ON_DESELECT);
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new Bai2Applet().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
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
        case INS_VIEW:
            Util.arrayCopyNonAtomic(tempBuffer, (short) 0, buf, (short) 0, BUFFER_SIZE);
            apdu.setOutgoingAndSend((short) 0, BUFFER_SIZE);
            break;
        case INS_CLEAR:
            clearBuffer();
            break;
        default:
            ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void input(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        short len = apdu.setIncomingAndReceive();
        if (state[1] == 0) {
            append(MA_NV, (short) 0, (short) MA_NV.length);
            append(HO_TEN_NV, (short) 0, (short) HO_TEN_NV.length);
        }
        if (state[1] >= FIELD_COUNT || buf[ISO7816.OFFSET_P1] != (byte) (state[1] + 1)) {
            ISOException.throwIt(ISO7816.SW_INCORRECT_P1P2);
        }
        if (len == 0 || (short) (state[0] + 1 + len) > BUFFER_SIZE) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }
        append(buf, ISO7816.OFFSET_CDATA, len);
    }

    private void append(byte[] src, short srcOffset, short len) {
        tempBuffer[state[0]] = (byte) len;
        Util.arrayCopyNonAtomic(src, srcOffset, tempBuffer, (short) (state[0] + 1), len);
        state[0] = (short) (state[0] + 1 + len);
        state[1]++;
    }

    // Overwrite every byte with 0. The RAM itself stays reserved for the next use.
    private void clearBuffer() {
        Util.arrayFillNonAtomic(tempBuffer, (short) 0, BUFFER_SIZE, (byte) 0x00);
        state[0] = 0;
        state[1] = 0;
    }
}

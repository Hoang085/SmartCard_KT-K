package bai4host;

import javacard.framework.*;

// Server applet: owns the attendance list and shares xemLuong() with the client applet.
// Package AID: "EMPHOST4", applet AID: "EMPHOST41".
public class HostApplet extends Applet implements LuongInterface {
    private static final byte[] CLIENT_AID = { 'E', 'M', 'P', 'C', 'L', 'I', '4', '0', '1' };

    private static final short RECORD_SIZE = (short) 3;
    private static final short OFF_WORK_DAYS = (short) 1;
    private static final short OFF_SALARY = (short) 2;
    private static final byte FULL_WORK_DAYS = (byte) 22;

    // Attendance list, each record = maNV, working days, full-month salary (million VND).
    // 01 is CT070320 - Mai Viet Hoang.
    private byte[] diemDanh;

    private HostApplet() {
        diemDanh = new byte[] {
            1, 22, 30,
            2, 20, 22,
            3, 11, 18
        };
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new HostApplet().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
    }

    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }
        ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
    }

    public Shareable getShareableInterfaceObject(AID clientAID, byte parameter) {
        if (!clientAID.equals(CLIENT_AID, (short) 0, (byte) CLIENT_AID.length)) {
            return null;
        }
        return this;
    }

    // Salary = full-month salary * working days / 22
    public byte xemLuong(byte maNV) {
        for (short i = 0; i < (short) diemDanh.length; i += RECORD_SIZE) {
            if (diemDanh[i] == maNV) {
                short total = (short) (diemDanh[(short) (i + OFF_SALARY)] * diemDanh[(short) (i + OFF_WORK_DAYS)]);
                return (byte) (total / FULL_WORK_DAYS);
            }
        }
        ISOException.throwIt(ISO7816.SW_RECORD_NOT_FOUND);
        return 0;
    }
}

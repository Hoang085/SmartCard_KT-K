package bai5;

import javacard.framework.*;
import javacard.security.*;

/*
 * Package AID: "EMPB5PKG", applet AID: "EMPB5APP1"
 * APDU (CLA=80, P1=P2=00):
 *   INS=20 VERIFY PIN  : Data = 4 ASCII digits. Default PIN: 1234
 *                        90 00 = correct, 63 Cx = wrong with x tries left (63 C0 = now blocked),
 *                        69 83 = card already blocked.
 *   INS=30 SIGN        : Data = message (1..255 bytes). Returns the 128-byte signature
 *                        (RSA-1024, SHA-1, PKCS#1 v1.5). 69 82 if PIN is not verified.
 *   INS=40 GET MODULUS : returns the public modulus.
 *   INS=41 GET EXPONENT: returns the public exponent.
 */
public class Bai5Applet extends Applet {
    private static final byte CLA_EMP = (byte) 0x80;
    private static final byte INS_VERIFY_PIN = (byte) 0x20;
    private static final byte INS_SIGN = (byte) 0x30;
    private static final byte INS_GET_MODULUS = (byte) 0x40;
    private static final byte INS_GET_EXPONENT = (byte) 0x41;

    private static final byte PIN_SIZE = (byte) 4;
    private static final byte PIN_TRY_LIMIT = (byte) 3;
    private static final short SW_PIN_FAILED = (short) 0x63C0;
    private static final byte[] DEFAULT_PIN = { '1', '2', '3', '4' };

    private OwnerPIN pin;
    private KeyPair keyPair;
    private Signature signature;

    private Bai5Applet() {
        pin = new OwnerPIN(PIN_TRY_LIMIT, PIN_SIZE);
        pin.update(DEFAULT_PIN, (short) 0, PIN_SIZE);
        keyPair = new KeyPair(KeyPair.ALG_RSA_CRT, KeyBuilder.LENGTH_RSA_1024);
        keyPair.genKeyPair();
        signature = Signature.getInstance(Signature.ALG_RSA_SHA_PKCS1, false);
    }

    public static void install(byte[] bArray, short bOffset, byte bLength) {
        new Bai5Applet().register(bArray, (short) (bOffset + 1), bArray[bOffset]);
    }

    public void deselect() {
        pin.reset();
    }

    public void process(APDU apdu) {
        if (selectingApplet()) {
            return;
        }
        byte[] buf = apdu.getBuffer();
        if (buf[ISO7816.OFFSET_CLA] != CLA_EMP) {
            ISOException.throwIt(ISO7816.SW_CLA_NOT_SUPPORTED);
        }
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        switch (buf[ISO7816.OFFSET_INS]) {
        case INS_VERIFY_PIN:
            verifyPin(apdu);
            break;
        case INS_SIGN:
            sign(apdu);
            break;
        case INS_GET_MODULUS:
            apdu.setOutgoingAndSend((short) 0, publicKey.getModulus(buf, (short) 0));
            break;
        case INS_GET_EXPONENT:
            apdu.setOutgoingAndSend((short) 0, publicKey.getExponent(buf, (short) 0));
            break;
        default:
            ISOException.throwIt(ISO7816.SW_INS_NOT_SUPPORTED);
        }
    }

    private void verifyPin(APDU apdu) {
        byte[] buf = apdu.getBuffer();
        short len = apdu.setIncomingAndReceive();
        if (pin.getTriesRemaining() == 0) {
            ISOException.throwIt(ISO7816.SW_FILE_INVALID);
        }
        if (len != PIN_SIZE) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }
        for (short i = 0; i < PIN_SIZE; i++) {
            byte digit = buf[(short) (ISO7816.OFFSET_CDATA + i)];
            if (digit < '0' || digit > '9') {
                ISOException.throwIt(ISO7816.SW_WRONG_DATA);
            }
        }
        if (!pin.check(buf, ISO7816.OFFSET_CDATA, PIN_SIZE)) {
            ISOException.throwIt((short) (SW_PIN_FAILED | pin.getTriesRemaining()));
        }
    }

    private void sign(APDU apdu) {
        if (!pin.isValidated()) {
            ISOException.throwIt(ISO7816.SW_SECURITY_STATUS_NOT_SATISFIED);
        }
        byte[] buf = apdu.getBuffer();
        short len = apdu.setIncomingAndReceive();
        if (len == 0) {
            ISOException.throwIt(ISO7816.SW_WRONG_LENGTH);
        }
        signature.init(keyPair.getPrivate(), Signature.MODE_SIGN);
        short remaining = (short) (buf[ISO7816.OFFSET_LC] & 0xFF);
        remaining -= len;
        while (remaining > 0) {
            signature.update(buf, ISO7816.OFFSET_CDATA, len);
            len = apdu.receiveBytes(ISO7816.OFFSET_CDATA);
            remaining -= len;
        }
        short sigLen = signature.sign(buf, ISO7816.OFFSET_CDATA, len, buf, (short) 0);
        apdu.setOutgoingAndSend((short) 0, sigLen);
    }
}

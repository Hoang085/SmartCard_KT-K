package host;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.RSAPublicKeySpec;
import java.util.Scanner;
import javax.smartcardio.ResponseAPDU;

public class HostBai5 {
    private static final String AID = "EMPB5APP1";
    private static final int INS_VERIFY_PIN = 0x20;
    private static final int INS_SIGN = 0x30;
    private static final int INS_GET_MODULUS = 0x40;
    private static final int INS_GET_EXPONENT = 0x41;
    private static final int MAX_LENGTH = 255;

    private static CardConnection card;
    private static PublicKey publicKey;
    private static byte[] signature;

    public static void main(String[] args) throws Exception {
        Scanner in = new Scanner(System.in);
        card = new CardConnection(AID);
        publicKey = readPublicKey();
        while (true) {
            System.out.println("\n1. Nhập PIN\n2. Ký dữ liệu\n3. Kiểm tra chữ ký vừa ký\n"
                    + "4. Reset thẻ (kiểm tra khóa không bị sinh lại)\n0. Thoát");
            System.out.print("Chọn: ");
            switch (in.nextLine().trim()) {
            case "1":
                System.out.print("PIN: ");
                verifyPin(in.nextLine().trim());
                break;
            case "2":
                System.out.print("Dữ liệu cần ký: ");
                sign(in.nextLine());
                break;
            case "3":
                System.out.print("Dữ liệu cần kiểm tra: ");
                verifySignature(in.nextLine());
                break;
            case "4":
                resetCard();
                break;
            case "0":
                card.close();
                return;
            default:
                System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    private static PublicKey readPublicKey() throws Exception {
        BigInteger modulus = new BigInteger(1, card.send(INS_GET_MODULUS, new byte[0]));
        BigInteger exponent = new BigInteger(1, card.send(INS_GET_EXPONENT, new byte[0]));
        return KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(modulus, exponent));
    }

    private static void verifyPin(String pin) throws Exception {
        int sw = card.transmit(INS_VERIFY_PIN, pin.getBytes(StandardCharsets.UTF_8)).getSW();
        if (sw == 0x9000) {
            System.out.println("PIN đúng.");
        } else if (sw == 0x63C0 || sw == 0x6983) {
            System.out.println("Thẻ đã bị khóa. Số lần thử còn lại: 0");
        } else if ((sw & 0xFFF0) == 0x63C0) {
            System.out.println("PIN sai. Số lần thử còn lại: " + (sw & 0x0F));
        } else {
            System.out.printf("PIN phải gồm đúng 4 chữ số (SW=%04X).%n", sw);
        }
    }

    private static void sign(String text) throws Exception {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        if (data.length == 0 || data.length > MAX_LENGTH) {
            System.out.println("Dữ liệu phải dài từ 1 đến 255 byte.");
            return;
        }
        ResponseAPDU response = card.transmit(INS_SIGN, data);
        if (response.getSW() == 0x6982) {
            System.out.println("Chưa xác thực PIN nên thẻ từ chối ký.");
        } else if (response.getSW() != 0x9000) {
            System.out.printf("Ký thất bại, SW=%04X%n", response.getSW());
        } else {
            signature = response.getData();
            System.out.println("Chữ ký: " + new BigInteger(1, signature).toString(16));
        }
    }

    private static void verifySignature(String text) throws Exception {
        if (signature == null) {
            System.out.println("Chưa có chữ ký nào, hãy ký trước.");
            return;
        }
        Signature verifier = Signature.getInstance("SHA1withRSA");
        verifier.initVerify(publicKey);
        verifier.update(text.getBytes(StandardCharsets.UTF_8));
        System.out.println(verifier.verify(signature) ? "Chữ ký HỢP LỆ." : "Chữ ký KHÔNG hợp lệ.");
    }

    private static void resetCard() throws Exception {
        card.reset();
        System.out.println(readPublicKey().equals(publicKey)
                ? "Đã reset. Khóa công khai không đổi, cần nhập lại PIN."
                : "Khóa công khai ĐÃ THAY ĐỔI sau khi reset!");
    }
}

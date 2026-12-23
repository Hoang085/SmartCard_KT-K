package host;

import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class HostBai1 {
    private static final String AID = "EMPB1APP1";
    private static final int INS_ECHO = 0x01;
    private static final int MAX_LENGTH = 255;

    private static final String MA_NV = "CT070320";
    private static final String HO_TEN = "Mai Việt Hoàng";

    public static void main(String[] args) throws Exception {
        Scanner in = new Scanner(System.in);
        System.out.print("Nhập phòng ban: ");
        String phongBan = in.nextLine().trim();
        System.out.print("Nhập ngày vào làm (dd/mm/yyyy): ");
        String ngayVaoLam = in.nextLine().trim();

        String message = String.join("|", MA_NV, HO_TEN, phongBan, ngayVaoLam);
        byte[] data = message.getBytes(StandardCharsets.UTF_8);
        if (data.length > MAX_LENGTH || message.split("\\|", -1).length != 4) {
            System.out.println("Dữ liệu quá dài hoặc có chứa ký tự '|'.");
            return;
        }

        CardConnection card = new CardConnection(AID);
        String echoed = new String(card.send(INS_ECHO, data), StandardCharsets.UTF_8);
        card.close();

        String[] fields = echoed.split("\\|", -1);
        System.out.println("--- Thông tin thẻ gửi lại ---");
        System.out.println("Mã nhân viên : " + fields[0]);
        System.out.println("Họ tên       : " + fields[1]);
        System.out.println("Phòng ban    : " + fields[2]);
        System.out.println("Ngày vào làm : " + fields[3]);
        System.out.println("Khớp với chuỗi đã gửi: " + (echoed.equals(message) ? "Đúng" : "Sai"));
    }
}

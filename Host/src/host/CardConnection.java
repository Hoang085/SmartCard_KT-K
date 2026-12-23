package host;

import java.util.List;
import javax.smartcardio.*;

public class CardConnection {
    private static final int CLA_EMP = 0x80;
    private static final int SW_OK = 0x9000;

    private final CardTerminal terminal;
    private final byte[] aid;
    private Card card;

    public CardConnection(String aid) throws Exception {
        this.aid = aid.getBytes("US-ASCII");
        this.terminal = findTerminal();
        connect();
    }

    private static CardTerminal findTerminal() throws CardException {
        List<CardTerminal> terminals = TerminalFactory.getDefault().terminals().list();
        for (CardTerminal t : terminals) {
            if (t.isCardPresent()) {
                return t;
            }
        }
        throw new CardException("Không thấy thẻ. Hãy chạy thẻ giả lập trong JCIDE trước. Đầu đọc: " + terminals);
    }

    private void connect() throws CardException {
        card = terminal.connect("*");
        check(card.getBasicChannel().transmit(new CommandAPDU(0x00, 0xA4, 0x04, 0x00, aid)));
    }

    // Resets the card, then selects the applet again
    public void reset() throws CardException {
        card.disconnect(true);
        connect();
    }

    public void close() throws CardException {
        card.disconnect(true);
    }

    // Sends a command and returns the raw response, whatever the status word is
    public ResponseAPDU transmit(int ins, byte[] data) throws CardException {
        return card.getBasicChannel().transmit(new CommandAPDU(CLA_EMP, ins, 0x00, 0x00, data, 256));
    }

    // Sends a command that must succeed and returns the response data
    public byte[] send(int ins, byte[] data) throws CardException {
        return check(transmit(ins, data)).getData();
    }

    private static ResponseAPDU check(ResponseAPDU response) throws CardException {
        if (response.getSW() != SW_OK) {
            throw new CardException(String.format("Thẻ trả về lỗi SW=%04X", response.getSW()));
        }
        return response;
    }
}

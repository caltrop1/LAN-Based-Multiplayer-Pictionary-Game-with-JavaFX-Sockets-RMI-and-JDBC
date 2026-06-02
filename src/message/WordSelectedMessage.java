package message;

public class WordSelectedMessage extends Message {
    private static final long serialVersionUID = 1L;

    private final String word;

    public WordSelectedMessage(String word) {
        this.word = word == null ? "" : word;
    }

    public String getWord() {
        return word;
    }
}

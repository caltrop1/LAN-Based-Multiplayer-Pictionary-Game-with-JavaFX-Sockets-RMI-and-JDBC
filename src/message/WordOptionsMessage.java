package message;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class WordOptionsMessage extends Message {
    private static final long serialVersionUID = 1L;

    private final List<String> options;

    public WordOptionsMessage(List<String> options) {
        this.options = new ArrayList<>(options);
    }

    public List<String> getOptions() {
        return Collections.unmodifiableList(options);
    }
}

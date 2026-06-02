package message;

public class DrawMessage extends Message {
    private static final long serialVersionUID = 1L;

    private final double startX;
    private final double startY;
    private final double endX;
    private final double endY;
    private final String color;
    private final boolean eraser;

    public DrawMessage(double startX, double startY, double endX, double endY, String color, boolean eraser) {
        this.startX = startX;
        this.startY = startY;
        this.endX = endX;
        this.endY = endY;
        this.color = color;
        this.eraser = eraser;
    }

    public double getStartX() {
        return startX;
    }

    public double getStartY() {
        return startY;
    }

    public double getEndX() {
        return endX;
    }

    public double getEndY() {
        return endY;
    }

    public String getColor() {
        return color;
    }

    public boolean isEraser() {
        return eraser;
    }
}

package nl.mecha_chameleon.mechachameleon.game;

public final class GameTimer {
    private int secondsRemaining;
    private int tickCounter;

    public void start(int seconds) {
        this.secondsRemaining = Math.max(0, seconds);
        this.tickCounter = 0;
    }

    public void stop() {
        this.secondsRemaining = 0;
        this.tickCounter = 0;
    }

    public boolean tick() {
        if (secondsRemaining <= 0) {
            return false;
        }

        tickCounter++;
        if (tickCounter < 20) {
            return false;
        }

        tickCounter = 0;
        secondsRemaining--;
        return true;
    }

    public boolean isDone() {
        return secondsRemaining <= 0;
    }

    public int secondsRemaining() {
        return secondsRemaining;
    }

    public String formatted() {
        int minutes = secondsRemaining / 60;
        int seconds = secondsRemaining % 60;
        return "%02d:%02d".formatted(minutes, seconds);
    }
}

package com.example.mememorygame;

public class MemoryCard {
    private int imageRes;
    private boolean isMatched;
    private boolean isFaceUp;

    public MemoryCard(int imageRes) {
        this.imageRes = imageRes;
        this.isMatched = false;
        this.isFaceUp = false;
    }

    public int getImageRes() {
        return imageRes;
    }

    public void setImageRes(int imageRes) {
        this.imageRes = imageRes;
    }

    public boolean isMatched() {
        return isMatched;
    }

    public void setMatched(boolean matched) {
        isMatched = matched;
    }

    public boolean isFaceUp() {
        return isFaceUp;
    }

    public void setFaceUp(boolean faceUp) {
        isFaceUp = faceUp;
    }
}

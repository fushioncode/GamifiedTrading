package com.trovefinance.gamifiedtrading.exception;

public class AssetNotFoundException extends BadRequestException {
    public AssetNotFoundException(String message) { super(message); }
}

package com.trovefinance.gamifiedtrading.api.dto;

import java.util.List;

public class PortfolioResponse {
    public String portfolioId;
    public String userId;
    public double cashBalance;
    public List<AssetResponse> assets;

    public PortfolioResponse() {}
}

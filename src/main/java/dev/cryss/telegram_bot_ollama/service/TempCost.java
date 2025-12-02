package dev.cryss.telegram_bot_ollama.service;

import java.time.LocalDate;

public class TempCost {
    public String description;
    public Double value;
    public Boolean installment;
    public Integer installmentTimes;
    public String category;
    public String paymentMode;
    public LocalDate date = LocalDate.now();
}

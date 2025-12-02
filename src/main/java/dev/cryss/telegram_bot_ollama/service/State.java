package dev.cryss.telegram_bot_ollama.service;

public enum State {
    STARSTART,
    ASK_DESCRIPTION,
    ASK_VALUE,
    ASK_IS_INSTALLMENT,
    ASK_INSTALLMENT_TIMES,
    ASK_CATEGORY,
    ASK_PAYMENT_MODE,
    FINISHED
}

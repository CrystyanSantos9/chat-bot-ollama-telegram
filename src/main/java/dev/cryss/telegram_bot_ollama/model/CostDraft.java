package dev.cryss.telegram_bot_ollama.model;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

@Document(collection = "costs")
@Getter
@Setter
public class CostDraft {
    @Id
    private String id;
    private String description;
    private Double value;
    private Boolean installment;
    private Integer installments;
    private String category;
    private String paymentMode;
    private LocalDate createdAt;

    @Override
    public String toString() {
        return "CostDraft {" +
                "id='" + id + "', " +
                "description='" + description + "', " +
                "value=" + value + ", " +
                "installments=" + installments + ", " +
                "category='" + category + "', " +
                "paymentMode='" + paymentMode + "', " +
                "date='" + createdAt + "'" +
                "}";
    }
}


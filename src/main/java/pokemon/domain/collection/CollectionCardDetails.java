package pokemon.domain.collection;

import pokemon.domain.card.CardDetails;

import java.time.LocalDate;

// One saved group of copies. A missing date means the copies were added before dates were tracked.
public record CollectionCardDetails(CardDetails card, int quantity, Condition condition,
                                    boolean holo, LocalDate dateAdded) {

    public CardDetails getCard() {
        return card;
    }

    public String getCardId() {
        return card.getId();
    }

    public int getQuantity() {
        return quantity;
    }

    public Condition getCondition() {
        return condition;
    }

    public boolean isHolo() {
        return holo;
    }

    public LocalDate getDateAdded() {
        return dateAdded;
    }

}

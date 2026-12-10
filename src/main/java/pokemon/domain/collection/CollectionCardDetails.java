package pokemon.domain.collection;

import pokemon.domain.card.CardDetails;

public class CollectionCardDetails {

    private final CardDetails card;
    private final int quantity;
    private final Condition condition;
    private final boolean holo;

    public CollectionCardDetails(CardDetails card, int quantity, Condition condition) {
        this(card, quantity, condition, card.isHolo());
    }

    public CollectionCardDetails(CardDetails card, int quantity, Condition condition, boolean holo) {
        this.card = card;
        this.quantity = quantity;
        this.condition = condition;
        this.holo = holo;
    }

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

}

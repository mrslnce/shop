package ir.ac.store.modules.feedback.domain.valueobject;

import ir.ac.store.shared.kernel.Rules;

public record Score(int value) {
    public Score { Rules.check(value >= 1 && value <= 5, "Rating must be between 1 and 5."); }
}

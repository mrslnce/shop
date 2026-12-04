package ir.ac.store.modules.feedback.domain.policy;

import ir.ac.store.shared.kernel.Rules;

public final class ReviewPolicy {
    private final int maximumLength;
    public ReviewPolicy(int maximumLength) {
        Rules.check(maximumLength > 0, "Maximum review length must be positive.");
        this.maximumLength = maximumLength;
    }
    public String validate(String text) {
        String checked = Rules.text(text, "Review text");
        Rules.check(checked.codePointCount(0, checked.length()) <= maximumLength, "Review text exceeds the maximum length.");
        return checked;
    }
}

package ui;

import javax.swing.JTextField;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

final class InstructorQuantityControl {
    private final JTextField field;
    private final IntSupplier availableQuantity;
    private final Consumer<String> showWarning;
    private final Runnable clearWarning;
    private final BooleanSupplier warningVisible;
    private final Runnable onChange;
    private boolean updatingField;

    InstructorQuantityControl(
            JTextField field,
            IntSupplier availableQuantity,
            Consumer<String> showWarning,
            Runnable clearWarning,
            BooleanSupplier warningVisible,
            Runnable onChange
    ) {
        this.field = field;
        this.availableQuantity = availableQuantity;
        this.showWarning = showWarning;
        this.clearWarning = clearWarning;
        this.warningVisible = warningVisible;
        this.onChange = onChange;
        installTypingFilter();
    }

    String getText() {
        return field.getText();
    }

    void setQuantityText(String text) {
        updatingField = true;
        try {
            field.setText(text);
        } finally {
            updatingField = false;
        }
        onChange.run();
    }

    int parseCurrentQuantity(int fallback) {
        String raw = field.getText().trim();
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    void stepQuantity(int delta) {
        int available = availableQuantity.getAsInt();
        if (available <= 0) {
            return;
        }
        int current = parseCurrentQuantity(1);
        int next = Math.max(1, Math.min(available, current + delta));
        if (current + delta > available) {
            showWarning.accept("Warning: Quantity cannot exceed available stock (" + available + ").");
        } else if (warningVisible.getAsBoolean()) {
            clearWarning.run();
        }
        setQuantityText(String.valueOf(next));
    }

    private void installTypingFilter() {
        if (!(field.getDocument() instanceof AbstractDocument doc)) {
            return;
        }
        doc.setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                    throws BadLocationException {
                if (updatingField || string == null) {
                    super.insertString(fb, offset, string, attr);
                    return;
                }
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = new StringBuilder(current).insert(offset, string).toString();
                if (isAllowedCandidate(next)) {
                    super.insertString(fb, offset, string, attr);
                    onChange.run();
                }
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (updatingField) {
                    super.replace(fb, offset, length, text, attrs);
                    return;
                }
                String replacement = text == null ? "" : text;
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = new StringBuilder(current).replace(offset, offset + length, replacement).toString();
                if (isAllowedCandidate(next)) {
                    super.replace(fb, offset, length, text, attrs);
                    onChange.run();
                }
            }

            @Override
            public void remove(FilterBypass fb, int offset, int length) throws BadLocationException {
                if (updatingField) {
                    super.remove(fb, offset, length);
                    return;
                }
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = new StringBuilder(current).delete(offset, offset + length).toString();
                if (next.isEmpty() || isAllowedCandidate(next)) {
                    super.remove(fb, offset, length);
                    onChange.run();
                }
            }

            private boolean isAllowedCandidate(String candidate) {
                int available = availableQuantity.getAsInt();
                if (available <= 0) {
                    showWarning.accept("Warning: No units available for this item.");
                    return false;
                }
                if (candidate.isEmpty()) {
                    return true;
                }
                if (!candidate.matches("\\d+")) {
                    showWarning.accept("Warning: Enter numbers only (max " + available + ").");
                    return false;
                }
                try {
                    long value = Long.parseLong(candidate);
                    if (value > available) {
                        showWarning.accept("Warning: Quantity cannot exceed available stock (" + available + ").");
                        return false;
                    }
                    if (warningVisible.getAsBoolean()) {
                        clearWarning.run();
                    }
                    return true;
                } catch (NumberFormatException ex) {
                    showWarning.accept("Warning: Quantity cannot exceed available stock (" + available + ").");
                    return false;
                }
            }
        });
    }
}

package ui;

import model.BorrowRequest;
import model.Item;
import service.BorrowingSystem;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

final class AdminDataExport {
    private static final String[] HEADER = {
            "Record Type", "ID", "Item", "Category", "Quantity", "Available",
            "Total", "Condition", "Item Notes", "Borrower", "Room / Lab",
            "Requested Date", "Borrow Date", "Scheduled Return Date",
            "Actual Return Date", "Admin Note", "Status"
    };

    private AdminDataExport() {
    }

    static void writeCsv(BorrowingSystem system, Path destination) throws IOException {
        Path absoluteDestination = destination.toAbsolutePath();
        Path parent = absoluteDestination.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(absoluteDestination, StandardCharsets.UTF_8)) {
            writeRow(writer, HEADER);
            for (Item item : system.getAllItems()) {
                writeRow(writer, new String[]{
                        "ITEM", value(item.getId()), item.getName(), item.getCategory(), "",
                        value(item.getAvailableQuantity()), value(item.getTotalQuantity()),
                        item.getConditionLabel(), item.getConditionNoteDisplay(), "", "", "", "",
                        "", "", "", item.getAdminStatusLabel()
                });
            }
            for (BorrowRequest request : system.getHistory()) {
                String recordType = request.getStatus() == BorrowRequest.Status.APPROVED
                        ? "ACTIVE BORROW"
                        : "REQUEST";
                writeRequest(writer, recordType, request);
            }
        }
    }

    private static void writeRequest(BufferedWriter writer, String recordType, BorrowRequest request)
            throws IOException {
        writeRow(writer, new String[]{
                recordType,
                value(request.getId()),
                request.getItem().getName(),
                request.getItem().getCategory(),
                value(request.getQuantity()),
                "",
                "",
                request.getItem().getConditionLabel(),
                request.getItem().getConditionNoteDisplay(),
                request.getBorrower().getFullName(),
                request.getRoomLabDisplay(),
                value(request.getRequestDate()),
                value(request.getBorrowDate()),
                value(request.getDueDate()),
                value(request.getReturnDate()),
                request.getAdminNoteDisplay(),
                value(request.getStatus())
        });
    }

    private static void writeRow(BufferedWriter writer, String[] values) throws IOException {
        for (int index = 0; index < values.length; index++) {
            if (index > 0) {
                writer.write(',');
            }
            writer.write('"');
            writer.write(values[index] == null ? "" : values[index].replace("\"", "\"\""));
            writer.write('"');
        }
        writer.newLine();
    }

    private static String value(Object value) {
        return value == null ? "" : value.toString();
    }
}

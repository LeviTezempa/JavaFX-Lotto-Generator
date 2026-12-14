package application;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javafx.application.Platform;

public class LottoDrawTask implements Runnable {

    public interface DrawCallback {
        void onSuccess(int dbRunId, String formattedNumbers);
        void onError(String errorMessage);
    }

    private final int min;
    private final int max;
    private final int quantity;
    private final LottoDao dao;
    private final DrawCallback callback;

    public LottoDrawTask(int min, int max, int quantity, LottoDao dao, DrawCallback callback) {
        this.min = min;
        this.max = max;
        this.quantity = quantity;
        this.dao = dao;
        this.callback = callback;
    }

    @Override
    public void run() {
        try {
            // Generate unique random numbers using SecureRandom
            SecureRandom secureRandom = new SecureRandom();
            Set<Integer> uniqueNumbers = new HashSet<>();
            int rangeSize = (max - min) + 1;

            while (uniqueNumbers.size() < quantity) {
                int num = secureRandom.nextInt(rangeSize) + min;
                uniqueNumbers.add(num);
            }

            // Sort in ascending order and format as comma-separated string
            List<Integer> sortedNumbers = new ArrayList<>(uniqueNumbers);
            Collections.sort(sortedNumbers);

            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < sortedNumbers.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(sortedNumbers.get(i));
            }
            String formattedResult = sb.toString();

            int dbRunId = dao.insertDraw(min, max, quantity, formattedResult);

            Platform.runLater(() -> callback.onSuccess(dbRunId, formattedResult));

        } catch (Exception ex) {
            Platform.runLater(() -> callback.onError("Database/Draw Error: " + ex.getMessage()));
        }
    }
}

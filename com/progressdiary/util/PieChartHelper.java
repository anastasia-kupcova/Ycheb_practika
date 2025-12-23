package com.progressdiary.util;

import com.progressdiary.model.Goal;
import javafx.scene.Node;
import javafx.scene.chart.PieChart;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.scene.layout.Region;
import java.util.ArrayList;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PieChartHelper {

    private static final Map<String, String> PROGRESS_COLORS = new HashMap<>();

    static {
        PROGRESS_COLORS.put("Низкий прогресс", "#FF6B6B");      // Красный (0-32%)
        PROGRESS_COLORS.put("Средний прогресс", "#FFD166");    // Желтый/Оранжевый (33-65%)
        PROGRESS_COLORS.put("Высокий прогресс", "#06D6A0");    // Зеленый (66-100%)
        PROGRESS_COLORS.put("Завершённые", "#4CAF50");         // Темно-зеленый для 100%
    }

    public static void setFixedColors(PieChart pieChart) {
        if (pieChart == null || pieChart.getData() == null) return;

        for (PieChart.Data data : pieChart.getData()) {
            String name = data.getName();
            String color = PROGRESS_COLORS.getOrDefault(getProgressTypeFromName(name), "#CCCCCC");

            String style = String.format(
                    "-fx-pie-color: %s; " +
                            "-fx-border-color: %s; " +
                            "-fx-border-width: 1px;",
                    color, darkenColor(color)
            );

            if (data.getNode() != null) {
                data.getNode().setStyle(style);
            } else {
                data.nodeProperty().addListener((obs, oldNode, newNode) -> {
                    if (newNode != null) {
                        newNode.setStyle(style);
                    }
                });
            }
        }
    }

    private static String getProgressTypeFromName(String name) {
        // Убираем часть с количеством в скобках и перенос строки
        String cleanName = name.split("\n")[0].trim();

        if (cleanName.contains("Низкий")) return "Низкий прогресс";
        if (cleanName.contains("Средний")) return "Средний прогресс";
        if (cleanName.contains("Высокий")) return "Высокий прогресс";
        if (cleanName.contains("Завершённые")) return "Завершённые";
        return "";
    }

    private static String darkenColor(String hexColor) {
        try {
            Color color = Color.web(hexColor);
            Color darker = color.darker();
            return String.format("#%02X%02X%02X",
                    (int)(darker.getRed() * 255),
                    (int)(darker.getGreen() * 255),
                    (int)(darker.getBlue() * 255));
        } catch (Exception e) {
            return "#000000";
        }
    }

    public static void updateGoalProgressChart(PieChart pieChart,
                                               List<Goal> goals) {
        if (pieChart == null) return;
        pieChart.getData().clear();

        if (goals == null || goals.isEmpty()) {
            PieChart.Data noData = new PieChart.Data("Нет целей", 1);
            pieChart.getData().add(noData);
            pieChart.setLabelsVisible(false);
            return;
        }

        // Считаем количество целей по категориям
        int lowCount = 0, mediumCount = 0, highCount = 0, completedCount = 0;

        for (Goal goal : goals) {
            int progress = goal.getProgress();

            if (progress == 100 || goal.isCompleted()) {
                completedCount++;
            } else if (progress >= 66) {
                highCount++;
            } else if (progress >= 33) {
                mediumCount++;
            } else {
                lowCount++;
            }
        }

        // Создаем данные диаграммы с названием и количеством
        if (lowCount > 0) {
            PieChart.Data lowData = new PieChart.Data("Низкий прогресс\n(" + lowCount + ")", lowCount);
            pieChart.getData().add(lowData);
        }

        if (mediumCount > 0) {
            PieChart.Data mediumData = new PieChart.Data("Средний прогресс\n(" + mediumCount + ")", mediumCount);
            pieChart.getData().add(mediumData);
        }

        if (highCount > 0) {
            PieChart.Data highData = new PieChart.Data("Высокий прогресс\n(" + highCount + ")", highCount);
            pieChart.getData().add(highData);
        }

        if (completedCount > 0) {
            PieChart.Data completedData = new PieChart.Data("Завершённые\n(" + completedCount + ")", completedCount);
            pieChart.getData().add(completedData);
        }

        // Устанавливаем фиксированные цвета
        setFixedColors(pieChart);

        // Настраиваем отображение меток - УБИРАЕМ ПОЛУЖИРНЫЙ ШРИФТ
        pieChart.setLabelsVisible(true);
        pieChart.setLegendVisible(false);
        pieChart.setStartAngle(90);

        // Устанавливаем стиль для подписей - ОБЫЧНЫЙ ШРИФТ, НЕ ПОЛУЖИРНЫЙ
        pieChart.setStyle(
                "-fx-font-size: 12px; " +
                        "-fx-font-weight: normal; " +  // Убираем bold
                        "-fx-pie-label-line-length: 15px;"
        );

        // Дополнительно применяем стиль к уже созданным элементам
        applyNormalFontToLabels(pieChart);
    }

    // Новый метод для применения обычного шрифта к меткам
    private static void applyNormalFontToLabels(PieChart pieChart) {
        // Применяем стиль к существующим меткам
        for (PieChart.Data data : pieChart.getData()) {
            if (data.getNode() != null) {
                Node node = data.getNode();
                // Находим текстовую метку
                Node labelNode = node.lookup(".chart-pie-label");
                if (labelNode instanceof Text) {
                    Text text = (Text) labelNode;
                    text.setStyle("-fx-font-weight: normal; -fx-font-size: 12px;");
                }
            } else {
                // Если узел еще не создан, добавляем слушатель
                data.nodeProperty().addListener((obs, oldNode, newNode) -> {
                    if (newNode != null) {
                        // Ждем немного, чтобы узел полностью инициализировался
                        javafx.application.Platform.runLater(() -> {
                            Node labelNode = newNode.lookup(".chart-pie-label");
                            if (labelNode instanceof Text) {
                                Text text = (Text) labelNode;
                                text.setStyle("-fx-font-weight: normal; -fx-font-size: 12px;");
                            }
                        });
                    }
                });
            }
        }

        // Также настраиваем стиль для будущих меток через CSS
        pieChart.lookupAll(".chart-pie-label").forEach(node -> {
            if (node instanceof Text) {
                Text text = (Text) node;
                text.setStyle("-fx-font-weight: normal; -fx-font-size: 12px;");
            }
        });
    }

    private static void setupChartWithNumbers(PieChart pieChart,
                                              int lowCount, int mediumCount,
                                              int highCount, int completedCount) {
        // Список счетчиков в порядке добавления в диаграмму
        List<Integer> counts = new ArrayList<>();
        if (lowCount > 0) counts.add(lowCount);
        if (mediumCount > 0) counts.add(mediumCount);
        if (highCount > 0) counts.add(highCount);
        if (completedCount > 0) counts.add(completedCount);

        // Устанавливаем цвета и добавляем числа
        int index = 0;
        for (PieChart.Data data : pieChart.getData()) {
            int count = counts.get(index);
            index++;

            // Определяем цвет в зависимости от типа сегмента
            String color;
            String segmentType = getSegmentTypeByIndex(index, lowCount, mediumCount, highCount, completedCount);

            switch (segmentType) {
                case "LOW":
                    color = PROGRESS_COLORS.get("Низкий прогресс");
                    break;
                case "MEDIUM":
                    color = PROGRESS_COLORS.get("Средний прогресс");
                    break;
                case "HIGH":
                    color = PROGRESS_COLORS.get("Высокий прогресс");
                    break;
                case "COMPLETED":
                    color = PROGRESS_COLORS.get("Завершённые");
                    break;
                default:
                    color = "#CCCCCC";
            }

            // Устанавливаем стиль для сегмента
            String style = String.format(
                    "-fx-pie-color: %s; " +
                            "-fx-border-color: %s; " +
                            "-fx-border-width: 1px;",
                    color, darkenColor(color)
            );

            // Добавляем число на сегмент
            data.nodeProperty().addListener((obs, oldNode, newNode) -> {
                if (newNode != null) {
                    // Устанавливаем стиль сегмента
                    newNode.setStyle(style);

                    // Создаем StackPane для размещения текста
                    StackPane segmentPane = new StackPane();

                    // Круг для сегмента
                    Region segment = (Region) newNode;
                    segment.setStyle(style);

                    // Текст с числом
                    Text countText = new Text(String.valueOf(count));
                    countText.setStyle("-fx-font-weight: normal; -fx-font-size: 16px; -fx-fill: white;"); // Обычный шрифт
                    countText.setTextAlignment(TextAlignment.CENTER);

                    // Добавляем круг и текст в StackPane
                    segmentPane.getChildren().addAll(segment, countText);

                    // Заменяем узел в данных (это работает через рефлексию)
                    try {
                        java.lang.reflect.Field nodeField = PieChart.Data.class.getDeclaredField("node");
                        nodeField.setAccessible(true);
                        nodeField.set(data, segmentPane);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            });
        }
    }

    private static String getSegmentTypeByIndex(int index,
                                                int lowCount, int mediumCount,
                                                int highCount, int completedCount) {
        // Вспомогательный метод для определения типа сегмента по индексу
        int currentIndex = 0;

        if (lowCount > 0) {
            currentIndex++;
            if (currentIndex == index) return "LOW";
        }

        if (mediumCount > 0) {
            currentIndex++;
            if (currentIndex == index) return "MEDIUM";
        }

        if (highCount > 0) {
            currentIndex++;
            if (currentIndex == index) return "HIGH";
        }

        if (completedCount > 0) {
            currentIndex++;
            if (currentIndex == index) return "COMPLETED";
        }

        return "UNKNOWN";
    }

    private static void addCountToSegments(PieChart pieChart) {
        for (PieChart.Data data : pieChart.getData()) {
            final int count = (int) data.getPieValue();

            data.nodeProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue != null) {
                    // Добавляем текст на сегмент
                    Text text = new Text(String.valueOf(count));
                    text.setStyle("-fx-font-weight: normal; -fx-font-size: 16px; -fx-fill: white;"); // Обычный шрифт

                    // Центрируем текст
                    text.setTranslateY(-5);

                    // Добавляем текст как дочерний элемент
                    ((StackPane) newValue).getChildren().add(text);
                }
            });
        }
    }

    private static void setupSegmentAppearance(PieChart pieChart) {
        for (PieChart.Data data : pieChart.getData()) {
            // Устанавливаем стиль для текста на сегменте
            String name = data.getName();

            // Определяем цвет текста в зависимости от цвета сегмента
            String textColor = "#FFFFFF"; // Белый цвет по умолчанию

            // Добавляем CSS стили для отображения имени и значения
            data.nodeProperty().addListener((obs, oldNode, newNode) -> {
                if (newNode != null) {
                    // CSS для лучшего отображения текста
                    newNode.setStyle(newNode.getStyle() +
                            " -fx-pie-label-visible: true;" +
                            " -fx-label-line-length: 0;" + // Убираем линии к подписям
                            " -fx-pie-label-padding: 5;" +
                            " -fx-pie-label-line-color: transparent;");

                    // Настройка текстового узла
                    Node textNode = newNode.lookup(".chart-pie-label");
                    if (textNode instanceof Text) {
                        Text text = (Text) textNode;
                        text.setStyle("-fx-font-weight: normal; -fx-font-size: 12px; -fx-fill: " + textColor + ";"); // Обычный шрифт
                        text.setTextAlignment(TextAlignment.CENTER);
                    }
                }
            });
        }
    }

    private static int[] adjustPercentagesTo100(int low, int medium, int high, int completed) {
        int[] percents = {low, medium, high, completed};
        int sum = low + medium + high + completed;

        if (sum == 100) return percents;

        // Находим разницу
        int diff = 100 - sum;

        // Распределяем разницу по самым большим процентам
        int[] sortedIndices = getSortedIndicesByValue(percents);

        for (int i = 0; i < Math.abs(diff); i++) {
            if (diff > 0) {
                percents[sortedIndices[i % sortedIndices.length]]++;
            } else {
                if (percents[sortedIndices[i % sortedIndices.length]] > 0) {
                    percents[sortedIndices[i % sortedIndices.length]]--;
                }
            }
        }

        return percents;
    }

    private static int[] adjustTo100(int low, int medium, int high, int completed) {
        int[] percents = {low, medium, high, completed};
        int sum = low + medium + high + completed;

        if (sum == 100) return percents;

        int diff = 100 - sum;

        // Находим самый большой процент и корректируем его
        int maxIndex = 0;
        for (int i = 1; i < percents.length; i++) {
            if (percents[i] > percents[maxIndex]) {
                maxIndex = i;
            }
        }

        percents[maxIndex] += diff;

        return percents;
    }

    private static int[] getSortedIndicesByValue(int[] values) {
        Integer[] indices = new Integer[values.length];
        for (int i = 0; i < values.length; i++) {
            indices[i] = i;
        }

        Arrays.sort(indices, (a, b) -> Integer.compare(values[b], values[a]));

        int[] result = new int[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = indices[i];
        }
        return result;
    }

    private static double[] adjustPercentages(double... percents) {
        return percents;
    }

    // Метод для классификации прогресса целей
    public static ProgressCounts classifyGoalsByProgress(List<Goal> goals) {
        ProgressCounts counts = new ProgressCounts();

        for (Goal goal : goals) {
            if (goal.isCompleted() || goal.getProgress() == 100) {
                counts.completed++;
            } else if (goal.getProgress() >= 66) {
                counts.high++;
            } else if (goal.getProgress() >= 33) {
                counts.medium++;
            } else {
                counts.low++;
            }
        }

        return counts;
    }

    // Вспомогательный класс для подсчета
    public static class ProgressCounts {
        public long low = 0;
        public long medium = 0;
        public long high = 0;
        public long completed = 0;
    }
}
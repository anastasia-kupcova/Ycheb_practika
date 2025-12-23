package com.progressdiary.util;

import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.progressdiary.model.Goal;
import com.progressdiary.model.Task;
import com.progressdiary.model.User;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PDFExporter {
    // Константы для цветов
    private static final com.itextpdf.kernel.colors.Color LIGHT_GREEN =
            new com.itextpdf.kernel.colors.DeviceRgb(144, 238, 144);
    private static final com.itextpdf.kernel.colors.Color LIGHT_YELLOW =
            new com.itextpdf.kernel.colors.DeviceRgb(255, 255, 224);
    private static final com.itextpdf.kernel.colors.Color LIGHT_BLUE =
            new com.itextpdf.kernel.colors.DeviceRgb(173, 216, 230);

    public static void exportToPDF(User user, List<Goal> goals, List<Task> tasks,
                                   String filePath) throws IOException {
        PdfWriter writer = new PdfWriter(filePath);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf);

        // УМЕНЬШАЕМ ВЕРХНИЕ И НИЖНИЕ ОТСТУПЫ ДЛЯ ЭКОНОМИИ МЕСТА
        document.setTopMargin(30);    // было ~50, уменьшаем
        document.setBottomMargin(30); // было ~50, уменьшаем
        document.setLeftMargin(40);
        document.setRightMargin(40);

        PdfFont font;
        PdfFont boldFont;

        try {
            // Вариант 1: Пробуем загрузить Times New Roman из системной папки
            font = loadTimesNewRomanFont();

            if (font == null) {
                // Вариант 2: Если не удалось, используем Helvetica с английским текстом
                font = PdfFontFactory.createFont(StandardFonts.HELVETICA);
                boldFont = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
                System.out.println("Times New Roman не найден, используем Helvetica");
                createEnglishPDF(document, font, boldFont, user, goals, tasks);
            } else {
                // Используем Times New Roman для русского текста
                // Пробуем загрузить жирную версию шрифта
                boldFont = loadTimesNewRomanBoldFont();
                if (boldFont == null) {
                    boldFont = font; // Используем тот же шрифт, если жирный не найден
                }
                System.out.println("Используем Times New Roman для русского текста");
                createRussianPDF(document, font, boldFont, user, goals, tasks);
            }

        } catch (Exception e) {
            e.printStackTrace();
            throw new IOException("Ошибка при создании PDF: " + e.getMessage(), e);
        } finally {
            document.close();
        }
    }

    // Метод для загрузки Times New Roman (обычный) из системной папки
    private static PdfFont loadTimesNewRomanFont() {
        // Возможные пути к файлам Times New Roman
        String[] possiblePaths = {
                "C:\\Windows\\Fonts\\times.ttf",              // Обычный
                "C:\\Windows\\Fonts\\timesi.ttf",             // Курсив
                "C:\\Windows\\Fonts\\Times New Roman.ttf",    // Другой возможный путь
                "C:\\Windows\\Fonts\\times.TTF",              // Другой регистр
                "/System/Library/Fonts/Times New Roman.ttf",  // Для Mac
                "/usr/share/fonts/truetype/msttcorefonts/times.ttf", // Для Linux
        };

        return loadFontFromPaths(possiblePaths, "Times New Roman (обычный)");
    }

    // Метод для загрузки Times New Roman (жирный) из системной папки
    private static PdfFont loadTimesNewRomanBoldFont() {
        // Возможные пути к файлам Times New Roman Bold
        String[] possiblePaths = {
                "C:\\Windows\\Fonts\\timesbd.ttf",            // Полужирный
                "C:\\Windows\\Fonts\\timesbi.ttf",            // Полужирный курсив
                "C:\\Windows\\Fonts\\Times New Roman Bold.ttf", // Другой возможный путь
                "/System/Library/Fonts/Times New Roman Bold.ttf",  // Для Mac
        };

        return loadFontFromPaths(possiblePaths, "Times New Roman (жирный)");
    }

    // Общий метод для загрузки шрифта из путей
    private static PdfFont loadFontFromPaths(String[] possiblePaths, String fontName) {
        for (String path : possiblePaths) {
            try {
                if (Files.exists(Paths.get(path))) {
                    System.out.println("Пытаюсь загрузить " + fontName + " из: " + path);
                    InputStream fontStream = new FileInputStream(path);
                    byte[] fontData = fontStream.readAllBytes();
                    fontStream.close();

                    // Создаем шрифт с поддержкой Unicode
                    PdfFont font = PdfFontFactory.createFont(fontData, PdfEncodings.IDENTITY_H);
                    System.out.println(fontName + " успешно загружен из: " + path);
                    return font;
                }
            } catch (Exception e) {
                // Продолжаем пробовать другие пути
                System.out.println("Не удалось загрузить " + fontName + " из " + path + ": " + e.getMessage());
            }
        }

        System.out.println(fontName + " не найден ни по одному из путей");
        return null;
    }

    // Метод для создания PDF с русским текстом
    private static void createRussianPDF(Document document, PdfFont font, PdfFont boldFont,
                                         User user, List<Goal> goals, List<Task> tasks) {
        // Заголовок - уменьшаем отступы
        Paragraph title = new Paragraph("Отчет Progress Diary")
                .setFont(boldFont)
                .setFontSize(18)  // уменьшаем с 20
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(10);  // уменьшаем с 20
        document.add(title);

        // Информация о пользователе с фоном - уменьшаем отступы
        Cell userInfoCell = new Cell()
                .setBackgroundColor(LIGHT_BLUE)
                .setPadding(8);  // уменьшаем с 10

        Paragraph userInfo = new Paragraph("Информация о пользователе")
                .setFont(boldFont)
                .setFontSize(13)  // уменьшаем с 14
                .setMarginBottom(3);  // уменьшаем с 5

        Paragraph username = new Paragraph("Пользователь: " + user.getUsername())
                .setFont(font)
                .setFontSize(11);  // уменьшаем с 12

        Paragraph email = new Paragraph("Email: " + user.getEmail())
                .setFont(font)
                .setFontSize(11);  // уменьшаем с 12

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        Paragraph reportDate = new Paragraph("Дата отчета: " + LocalDate.now().format(formatter))
                .setFont(font)
                .setFontSize(11)  // уменьшаем с 12
                .setMarginBottom(3);  // уменьшаем с 5

        userInfoCell.add(userInfo);
        userInfoCell.add(username);
        userInfoCell.add(email);
        userInfoCell.add(reportDate);
        document.add(userInfoCell);

        // Уменьшаем отступ между секциями
        document.add(new Paragraph(" ").setMarginBottom(5));  // компактный отступ

        // Цели
        if (!goals.isEmpty()) {
            Paragraph goalsTitle = new Paragraph("Цели")
                    .setFont(boldFont)
                    .setFontSize(15)  // уменьшаем с 16
                    .setMarginBottom(5);  // уменьшаем с 10
            document.add(goalsTitle);

            Table goalsTable = new Table(UnitValue.createPercentArray(new float[]{25, 25, 15, 15, 15}));
            goalsTable.setWidth(UnitValue.createPercentValue(100))
                    .setMarginBottom(10);  // уменьшаем с 20

            // Заголовки таблицы - уменьшаем отступы
            String[] goalHeaders = {"Название", "Описание", "Дата начала", "Дата окончания", "Статус"};
            for (String header : goalHeaders) {
                Cell headerCell = new Cell()
                        .add(new Paragraph(header).setFont(boldFont).setFontSize(11))  // уменьшаем шрифт
                        .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                        .setTextAlignment(TextAlignment.CENTER)
                        .setPadding(3);  // уменьшаем с 5
                goalsTable.addHeaderCell(headerCell);
            }

            // Данные - уменьшаем отступы и шрифт
            for (Goal goal : goals) {
                goalsTable.addCell(createCompactCell(goal.getTitle(), font));
                goalsTable.addCell(createCompactCell(goal.getDescription(), font));

                String startDateStr = goal.getStartDate() != null ?
                        goal.getStartDate().format(formatter) : "Не указано";
                goalsTable.addCell(createCompactCell(startDateStr, font, TextAlignment.CENTER));

                String endDateStr = goal.getEndDate() != null ?
                        goal.getEndDate().format(formatter) : "Не указано";
                goalsTable.addCell(createCompactCell(endDateStr, font, TextAlignment.CENTER));

                goalsTable.addCell(createCompactGoalStatusCell(goal, font));
            }
            document.add(goalsTable);
        } else {
            document.add(new Paragraph("Нет целей для отображения")
                    .setFont(font)
                    .setFontSize(11)  // уменьшаем с 12
                    .setItalic()
                    .setMarginBottom(10));  // уменьшаем с 20
        }

        // Компактный отступ между таблицами
        document.add(new Paragraph(" ").setMarginBottom(5));

        // Задачи
        if (!tasks.isEmpty()) {
            Paragraph tasksTitle = new Paragraph("Задачи")
                    .setFont(boldFont)
                    .setFontSize(15)  // уменьшаем с 16
                    .setMarginBottom(5);  // уменьшаем с 10
            document.add(tasksTitle);

            Table tasksTable = new Table(UnitValue.createPercentArray(new float[]{18, 22, 15, 15, 15, 10}));
            tasksTable.setWidth(UnitValue.createPercentValue(100))
                    .setMarginBottom(10);  // уменьшаем с 20

            // Заголовки таблицы - уменьшаем отступы
            String[] taskHeaders = {"Название", "Описание", "Категория", "Приоритет", "Срок", "Статус"};
            for (String header : taskHeaders) {
                Cell headerCell = new Cell()
                        .add(new Paragraph(header).setFont(boldFont).setFontSize(11))  // уменьшаем шрифт
                        .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                        .setTextAlignment(TextAlignment.CENTER)
                        .setPadding(3);  // уменьшаем с 5
                tasksTable.addHeaderCell(headerCell);
            }

            // Данные - уменьшаем отступы и шрифт
            for (Task task : tasks) {
                tasksTable.addCell(createCompactCell(task.getTitle(), font));
                tasksTable.addCell(createCompactCell(task.getDescription(), font));

                String categoryName = getCategoryName(task);
                tasksTable.addCell(createCompactCell(categoryName, font));

                String priorityStr = getRussianPriority(task.getPriority());
                tasksTable.addCell(createCompactCell(priorityStr, font, TextAlignment.CENTER));

                String dueDateStr = task.getDueDate() != null ?
                        task.getDueDate().format(formatter) : "Не указано";
                tasksTable.addCell(createCompactCell(dueDateStr, font, TextAlignment.CENTER));

                tasksTable.addCell(createCompactTaskStatusCell(task, font));
            }
            document.add(tasksTable);
        } else {
            document.add(new Paragraph("Нет задач для отображения")
                    .setFont(font)
                    .setFontSize(11)  // уменьшаем с 12
                    .setItalic()
                    .setMarginBottom(10));  // уменьшаем с 20
        }

        // Компактный отступ перед статистикой
        document.add(new Paragraph(" ").setMarginBottom(5));

        // Статистика
        Paragraph statsTitle = new Paragraph("Статистика")
                .setFont(boldFont)
                .setFontSize(15)  // уменьшаем с 16
                .setMarginBottom(5);  // уменьшаем с 10
        document.add(statsTitle);

        Table statsTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}));
        statsTable.setWidth(UnitValue.createPercentValue(100))
                .setMarginBottom(10);  // уменьшаем отступ

        // Подсчет статистики
        long completedGoals = goals.stream().filter(g ->
                g.isCompleted() || (g.getStatus() != null &&
                        "COMPLETED".equalsIgnoreCase(g.getStatus().toString()))).count();

        long completedTasks = tasks.stream().filter(t ->
                t.isCompleted() || (t.getStatus() != null &&
                        "COMPLETED".equalsIgnoreCase(t.getStatus().toString()))).count();

        statsTable.addCell(createCompactStatCell("Всего целей:", String.valueOf(goals.size()), font, boldFont));
        statsTable.addCell(createCompactStatCell("Выполнено целей:",
                String.format("%d (%.1f%%)", completedGoals,
                        goals.isEmpty() ? 0 : (completedGoals * 100.0 / goals.size())), font, boldFont));

        statsTable.addCell(createCompactStatCell("Всего задач:", String.valueOf(tasks.size()), font, boldFont));
        statsTable.addCell(createCompactStatCell("Выполнено задач:",
                String.format("%d (%.1f%%)", completedTasks,
                        tasks.isEmpty() ? 0 : (completedTasks * 100.0 / tasks.size())), font, boldFont));

        document.add(statsTable);

        // Итог - компактная версия
        Paragraph summary = new Paragraph("Итог: " +
                (completedGoals + completedTasks) + " выполненных элементов")
                .setFont(boldFont)
                .setFontSize(13)  // уменьшаем с 14
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(5)  // уменьшаем с 20
                .setMarginBottom(5);
        document.add(summary);
    }

    // Метод для создания PDF с английским текстом (fallback)
    private static void createEnglishPDF(Document document, PdfFont font, PdfFont boldFont,
                                         User user, List<Goal> goals, List<Task> tasks) {
        // Те же оптимизации, что и для русского PDF, но на английском
        Paragraph title = new Paragraph("Progress Diary Report")
                .setFont(boldFont)
                .setFontSize(18)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(10);
        document.add(title);

        Cell userInfoCell = new Cell()
                .setBackgroundColor(LIGHT_BLUE)
                .setPadding(8);

        Paragraph userInfo = new Paragraph("User Information")
                .setFont(boldFont)
                .setFontSize(13)
                .setMarginBottom(3);

        Paragraph username = new Paragraph("User: " + user.getUsername())
                .setFont(font)
                .setFontSize(11);

        Paragraph email = new Paragraph("Email: " + user.getEmail())
                .setFont(font)
                .setFontSize(11);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        Paragraph reportDate = new Paragraph("Report Date: " + LocalDate.now().format(formatter))
                .setFont(font)
                .setFontSize(11)
                .setMarginBottom(3);

        userInfoCell.add(userInfo);
        userInfoCell.add(username);
        userInfoCell.add(email);
        userInfoCell.add(reportDate);
        document.add(userInfoCell);

        document.add(new Paragraph(" ").setMarginBottom(5));

        // Goals section
        if (!goals.isEmpty()) {
            Paragraph goalsTitle = new Paragraph("Goals")
                    .setFont(boldFont)
                    .setFontSize(15)
                    .setMarginBottom(5);
            document.add(goalsTitle);

            Table goalsTable = new Table(UnitValue.createPercentArray(new float[]{25, 25, 15, 15, 15}));
            goalsTable.setWidth(UnitValue.createPercentValue(100))
                    .setMarginBottom(10);

            String[] goalHeaders = {"Title", "Description", "Start Date", "End Date", "Status"};
            for (String header : goalHeaders) {
                Cell headerCell = new Cell()
                        .add(new Paragraph(header).setFont(boldFont).setFontSize(11))
                        .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                        .setTextAlignment(TextAlignment.CENTER)
                        .setPadding(3);
                goalsTable.addHeaderCell(headerCell);
            }

            for (Goal goal : goals) {
                goalsTable.addCell(createCompactCell(goal.getTitle(), font));
                goalsTable.addCell(createCompactCell(goal.getDescription(), font));

                String startDateStr = goal.getStartDate() != null ?
                        goal.getStartDate().format(formatter) : "Not set";
                goalsTable.addCell(createCompactCell(startDateStr, font, TextAlignment.CENTER));

                String endDateStr = goal.getEndDate() != null ?
                        goal.getEndDate().format(formatter) : "Not set";
                goalsTable.addCell(createCompactCell(endDateStr, font, TextAlignment.CENTER));

                goalsTable.addCell(createCompactEnglishGoalStatusCell(goal, font));
            }
            document.add(goalsTable);
        }

        document.add(new Paragraph(" ").setMarginBottom(5));

        // Tasks section
        if (!tasks.isEmpty()) {
            Paragraph tasksTitle = new Paragraph("Tasks")
                    .setFont(boldFont)
                    .setFontSize(15)
                    .setMarginBottom(5);
            document.add(tasksTitle);

            Table tasksTable = new Table(UnitValue.createPercentArray(new float[]{18, 22, 15, 15, 15, 10}));
            tasksTable.setWidth(UnitValue.createPercentValue(100))
                    .setMarginBottom(10);

            String[] taskHeaders = {"Title", "Description", "Category", "Priority", "Due Date", "Status"};
            for (String header : taskHeaders) {
                Cell headerCell = new Cell()
                        .add(new Paragraph(header).setFont(boldFont).setFontSize(11))
                        .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                        .setTextAlignment(TextAlignment.CENTER)
                        .setPadding(3);
                tasksTable.addHeaderCell(headerCell);
            }

            for (Task task : tasks) {
                tasksTable.addCell(createCompactCell(task.getTitle(), font));
                tasksTable.addCell(createCompactCell(task.getDescription(), font));

                String categoryName = getEnglishCategoryName(task);
                tasksTable.addCell(createCompactCell(categoryName, font));

                String priorityStr = getEnglishPriority(task.getPriority());
                tasksTable.addCell(createCompactCell(priorityStr, font, TextAlignment.CENTER));

                String dueDateStr = task.getDueDate() != null ?
                        task.getDueDate().format(formatter) : "Not set";
                tasksTable.addCell(createCompactCell(dueDateStr, font, TextAlignment.CENTER));

                tasksTable.addCell(createCompactEnglishTaskStatusCell(task, font));
            }
            document.add(tasksTable);
        }

        document.add(new Paragraph(" ").setMarginBottom(5));

        // Statistics
        Paragraph statsTitle = new Paragraph("Statistics")
                .setFont(boldFont)
                .setFontSize(15)
                .setMarginBottom(5);
        document.add(statsTitle);

        Table statsTable = new Table(UnitValue.createPercentArray(new float[]{50, 50}));
        statsTable.setWidth(UnitValue.createPercentValue(100))
                .setMarginBottom(10);

        long completedGoals = goals.stream().filter(g ->
                g.isCompleted() || (g.getStatus() != null &&
                        "COMPLETED".equalsIgnoreCase(g.getStatus().toString()))).count();

        long completedTasks = tasks.stream().filter(t ->
                t.isCompleted() || (t.getStatus() != null &&
                        "COMPLETED".equalsIgnoreCase(t.getStatus().toString()))).count();

        statsTable.addCell(createCompactStatCell("Total Goals:", String.valueOf(goals.size()), font, boldFont));
        statsTable.addCell(createCompactStatCell("Completed Goals:",
                String.format("%d (%.1f%%)", completedGoals,
                        goals.isEmpty() ? 0 : (completedGoals * 100.0 / goals.size())), font, boldFont));

        statsTable.addCell(createCompactStatCell("Total Tasks:", String.valueOf(tasks.size()), font, boldFont));
        statsTable.addCell(createCompactStatCell("Completed Tasks:",
                String.format("%d (%.1f%%)", completedTasks,
                        tasks.isEmpty() ? 0 : (completedTasks * 100.0 / tasks.size())), font, boldFont));

        document.add(statsTable);

        // Summary
        Paragraph summary = new Paragraph("Summary: " +
                (completedGoals + completedTasks) + " completed items")
                .setFont(boldFont)
                .setFontSize(13)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(5)
                .setMarginBottom(5);
        document.add(summary);
    }

    // КОМПАКТНЫЕ ВЕРСИИ ВСПОМОГАТЕЛЬНЫХ МЕТОДОВ (с уменьшенными отступами)

    private static Cell createCompactCell(String text, PdfFont font) {
        String displayText = text != null ? text : "";
        return new Cell()
                .add(new Paragraph(displayText).setFont(font).setFontSize(10))  // уменьшаем шрифт
                .setPadding(2);  // уменьшаем с 5
    }

    private static Cell createCompactCell(String text, PdfFont font, TextAlignment alignment) {
        String displayText = text != null ? text : "";
        return new Cell()
                .add(new Paragraph(displayText).setFont(font).setFontSize(10))  // уменьшаем шрифт
                .setPadding(2)  // уменьшаем с 5
                .setTextAlignment(alignment);
    }

    private static Cell createCompactGoalStatusCell(Goal goal, PdfFont font) {
        String statusStr = getRussianGoalStatus(goal.getStatus());
        Cell statusCell = new Cell()
                .add(new Paragraph(statusStr).setFont(font).setFontSize(10))  // уменьшаем шрифт
                .setPadding(2)  // уменьшаем с 5
                .setTextAlignment(TextAlignment.CENTER);

        if (goal.isCompleted() || (goal.getStatus() != null &&
                "COMPLETED".equalsIgnoreCase(goal.getStatus().toString()))) {
            statusCell.setBackgroundColor(LIGHT_GREEN);
        } else if (goal.getStatus() != null &&
                "IN_PROGRESS".equalsIgnoreCase(goal.getStatus().toString())) {
            statusCell.setBackgroundColor(LIGHT_YELLOW);
        }

        return statusCell;
    }

    private static Cell createCompactEnglishGoalStatusCell(Goal goal, PdfFont font) {
        String statusStr = getEnglishGoalStatus(goal.getStatus());
        Cell statusCell = new Cell()
                .add(new Paragraph(statusStr).setFont(font).setFontSize(10))
                .setPadding(2)
                .setTextAlignment(TextAlignment.CENTER);

        if (goal.isCompleted() || (goal.getStatus() != null &&
                "COMPLETED".equalsIgnoreCase(goal.getStatus().toString()))) {
            statusCell.setBackgroundColor(LIGHT_GREEN);
        } else if (goal.getStatus() != null &&
                "IN_PROGRESS".equalsIgnoreCase(goal.getStatus().toString())) {
            statusCell.setBackgroundColor(LIGHT_YELLOW);
        }

        return statusCell;
    }

    private static Cell createCompactTaskStatusCell(Task task, PdfFont font) {
        String statusStr = getRussianTaskStatus(task.getStatus());
        Cell statusCell = new Cell()
                .add(new Paragraph(statusStr).setFont(font).setFontSize(10))  // уменьшаем шрифт
                .setPadding(2)  // уменьшаем с 5
                .setTextAlignment(TextAlignment.CENTER);

        if (task.isCompleted() || (task.getStatus() != null &&
                "COMPLETED".equalsIgnoreCase(task.getStatus().toString()))) {
            statusCell.setBackgroundColor(LIGHT_GREEN);
        } else if (task.isOverdue()) {
            statusCell.setBackgroundColor(new com.itextpdf.kernel.colors.DeviceRgb(255, 200, 200));
        }

        return statusCell;
    }

    private static Cell createCompactEnglishTaskStatusCell(Task task, PdfFont font) {
        String statusStr = getEnglishTaskStatus(task.getStatus());
        Cell statusCell = new Cell()
                .add(new Paragraph(statusStr).setFont(font).setFontSize(10))
                .setPadding(2)
                .setTextAlignment(TextAlignment.CENTER);

        if (task.isCompleted() || (task.getStatus() != null &&
                "COMPLETED".equalsIgnoreCase(task.getStatus().toString()))) {
            statusCell.setBackgroundColor(LIGHT_GREEN);
        } else if (task.isOverdue()) {
            statusCell.setBackgroundColor(new com.itextpdf.kernel.colors.DeviceRgb(255, 200, 200));
        }

        return statusCell;
    }

    private static String getCategoryName(Task task) {
        if (task.getCategory() != null && task.getCategory().getName() != null) {
            return task.getCategory().getName();
        }
        return "Без категории";
    }

    private static String getEnglishCategoryName(Task task) {
        if (task.getCategory() != null && task.getCategory().getName() != null) {
            return task.getCategory().getName();
        }
        return "No category";
    }

    // Компактная версия метода для создания ячеек статистики
    private static Cell createCompactStatCell(String label, String value, PdfFont font, PdfFont boldFont) {
        return new Cell()
                .add(new Paragraph(label).setFont(boldFont).setFontSize(11))  // уменьшаем шрифт
                .add(new Paragraph(value).setFont(font).setFontSize(11))  // уменьшаем шрифт
                .setPadding(5)  // уменьшаем с 10
                .setBorder(null);
    }

    // Перевод статуса цели на русский
    private static String getRussianGoalStatus(Goal.GoalStatus status) {
        if (status == null) return "Не указан";

        String statusStr = status.toString().toUpperCase();
        switch (statusStr) {
            case "NOT_STARTED":
                return "Не начата";
            case "IN_PROGRESS":
                return "В процессе";
            case "COMPLETED":
                return "Выполнена";
            case "CANCELLED":
                return "Отменена";
            default:
                return statusStr;
        }
    }

    // Получение статуса цели на английском
    private static String getEnglishGoalStatus(Goal.GoalStatus status) {
        if (status == null) return "Not set";
        return status.toString();
    }

    // Перевод статуса задачи на русский
    private static String getRussianTaskStatus(Task.TaskStatus status) {
        if (status == null) return "Не указан";

        String statusStr = status.toString().toUpperCase();
        switch (statusStr) {
            case "PENDING":
                return "В ожидании";
            case "IN_PROGRESS":
                return "В процессе";
            case "COMPLETED":
                return "Выполнена";
            case "CANCELLED":
                return "Отменена";
            default:
                return statusStr;
        }
    }

    // Получение статуса задачи на английском
    private static String getEnglishTaskStatus(Task.TaskStatus status) {
        if (status == null) return "Not set";
        return status.toString();
    }

    // Перевод приоритета на русский
    private static String getRussianPriority(Task.Priority priority) {
        if (priority == null) return "Не указан";

        String priorityStr = priority.toString().toUpperCase();
        switch (priorityStr) {
            case "LOW":
                return "Низкий";
            case "MEDIUM":
                return "Средний";
            case "HIGH":
                return "Высокий";
            default:
                return priorityStr;
        }
    }

    // Получение приоритета на английском
    private static String getEnglishPriority(Task.Priority priority) {
        if (priority == null) return "Not set";
        return priority.toString();
    }
}
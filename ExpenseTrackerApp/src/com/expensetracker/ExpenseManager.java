package com.expensetracker;

import java.io.*;
import java.util.*;

public class ExpenseManager {
    private static final String FILE_PATH = "expenses.csv";

    public static List<Expense> loadExpenses() {
        List<Expense> expenses = new ArrayList<>();
        File file = new File(FILE_PATH);
        if (!file.exists()) return expenses;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",");
                if (data.length == 4) {
                    expenses.add(new Expense(data[0], data[1], data[2], Double.parseDouble(data[3])));
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return expenses;
    }

    public static void saveExpenses(List<Expense> expenses) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(FILE_PATH))) {
            for (Expense exp : expenses) {
                writer.println(exp.getDate() + "," + exp.getCategory() + "," + exp.getDescription() + "," + exp.getAmount());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}

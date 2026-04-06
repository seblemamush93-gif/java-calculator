package calcu;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class Calcu extends JFrame implements ActionListener {

    private JTextField display;
    private boolean isCalculationDone = false;
    private String lastDeleted = ""; // Memory for CE (Undo)

    public Calcu() {
        // Window Setup
        setTitle("Simple Calculator");
        setSize(380, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // Top Title Label
        JLabel titleLabel = new JLabel("Simple Calculator", JLabel.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(new Color(0, 102, 204)); 
        titleLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        add(titleLabel, BorderLayout.NORTH);

        JPanel mainContent = new JPanel(new BorderLayout(5, 5));

        // Display Field
        display = new JTextField("");
        display.setFont(new Font("Arial", Font.BOLD, 30));
        display.setHorizontalAlignment(JTextField.RIGHT);
        display.setEditable(false);
        display.setBackground(Color.WHITE);
        display.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200), 2),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        mainContent.add(display, BorderLayout.NORTH);

        // Button Grid (6 rows, 4 columns)
        JPanel buttonPanel = new JPanel(new GridLayout(6, 4, 10, 10));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        String[] buttons = {
                "CE", "C", "X", "/",
                "7", "8", "9", "*",
                "4", "5", "6", "-",
                "1", "2", "3", "+",
                "( )", "0", ".", "(-)",
                "="
        };

        Color skyBlue = new Color(135, 206, 235);

        for (String text : buttons) {
            JButton btn = new JButton(text);
            btn.setFont(new Font("Arial", Font.BOLD, 20));
            btn.setFocusPainted(false);
            btn.addActionListener(this);
            
            // Color Logic
            // If the button is an operator or function, make it Sky Blue
            if ("+-*/=CXCE()(-)".contains(text.replace(" ", ""))) {
                btn.setBackground(skyBlue);
            } else {
                btn.setBackground(Color.WHITE);
            }
            buttonPanel.add(btn);
        }

        mainContent.add(buttonPanel, BorderLayout.CENTER);
        add(mainContent, BorderLayout.CENTER);

        setLocationRelativeTo(null); 
        setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        String command = e.getActionCommand();
        String currentText = display.getText();

        // 1. Numbers
        if (command.matches("[0-9]")) {
            if (isCalculationDone) { 
                display.setText(command); 
                isCalculationDone = false; 
            } else { 
                display.setText(currentText + command); 
            }
        } 
        // 2. Decimal
        else if (command.equals(".")) {
            display.setText(currentText + ".");
        } 
        // 3. Operators
        else if ("+-*/".contains(command)) {
            display.setText(currentText + command);
            isCalculationDone = false;
        } 
        // 4. Smart Parentheses
        else if (command.equals("( )")) {
            long openCount = currentText.chars().filter(ch -> ch == '(').count();
            long closeCount = currentText.chars().filter(ch -> ch == ')').count();
            
            // If empty or follows an operator/bracket, open new bracket
            if (currentText.isEmpty() || "+-*/(".contains(currentText.substring(currentText.length()-1))) {
                display.setText(currentText + "(");
            } 
            // If there's an unclosed bracket, close it
            else if (openCount > closeCount) {
                display.setText(currentText + ")");
            } 
            else {
                display.setText(currentText + "(");
            }
        } 
        // 5. Negative Sign
        else if (command.equals("(-)")) {
            display.setText(currentText + "-");
        } 
        // 6. Backspace (X)
        else if (command.equals("X")) {
            if (!currentText.isEmpty()) {
                lastDeleted = currentText.substring(currentText.length() - 1);
                display.setText(currentText.substring(0, currentText.length() - 1));
            }
        } 
        // 7. Undo (CE) - restores what was deleted by X
        else if (command.equals("CE")) {
            if (!lastDeleted.isEmpty()) {
                display.setText(currentText + lastDeleted);
                lastDeleted = "";
            }
        } 
        // 8. Clear (C)
        else if (command.equals("C")) {
            display.setText("");
            lastDeleted = "";
        } 
        // 9. Equals (=) - The heavy lifter
        else if (command.equals("=")) {
            try {
                double result = eval(currentText);
                // Format: remove .0 if it's an integer
                String out = (result == (long) result) ? String.format("%d", (long) result) : String.valueOf(result);
                display.setText(out);
                isCalculationDone = true;
            } catch (Exception ex) {
                display.setText("Error");
            }
        }
    }

    /**
     * MATH ENGINE: 
     * This method parses the string and follows math rules (PEMDAS).
     */
    public static double eval(final String str) {
        return new Object() {
            int pos = -1, ch;

            void nextChar() {
                ch = (++pos < str.length()) ? str.charAt(pos) : -1;
            }

            boolean eat(int charToEat) {
                while (ch == ' ') nextChar();
                if (ch == charToEat) {
                    nextChar();
                    return true;
                }
                return false;
            }

            double parse() {
                nextChar();
                double x = parseExpression();
                if (pos < str.length()) throw new RuntimeException("Unexpected: " + (char)ch);
                return x;
            }

            // Handles + and -
            double parseExpression() {
                double x = parseTerm();
                for (;;) {
                    if      (eat('+')) x += parseTerm();
                    else if (eat('-')) x -= parseTerm();
                    else return x;
                }
            }

            // Handles * and /
            double parseTerm() {
                double x = parseFactor();
                for (;;) {
                    if      (eat('*')) x *= parseFactor();
                    else if (eat('/')) x /= parseFactor();
                    else return x;
                }
            }

            // Handles numbers, parentheses, and signs
            double parseFactor() {
                if (eat('+')) return parseFactor(); 
                if (eat('-')) return -parseFactor();

                double x;
                int startPos = this.pos;
                if (eat('(')) { // Parentheses
                    x = parseExpression();
                    eat(')');
                } else if ((ch >= '0' && ch <= '9') || ch == '.') { // Numbers
                    while ((ch >= '0' && ch <= '9') || ch == '.') nextChar();
                    x = Double.parseDouble(str.substring(startPos, this.pos));
                } else {
                    throw new RuntimeException("Unexpected: " + (char)ch);
                }

                return x;
            }
        }.parse();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Calcu());
    }
}
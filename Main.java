package view;

import javax.swing.JOptionPane;

import controller.RedesController;

public class Main {
    public static void main(String[] args) {
        RedesController rc = new RedesController();
        String[] options = {"IP", "Ping", "Sair"};
        while (true) {
            int op = JOptionPane.showOptionDialog(null, "Escolha uma opção:", "Redes",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
            if (op == 0) {
                rc.ip();
            } else if (op == 1) {
                rc.ping();
            } else {
                break;
            }
        }
    }
}
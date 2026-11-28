package main.java.voyage;

import main.java.voyage.ui.InterfaceTextuelle;

/**
 * Programme qui lance le projet
 */

public class Main{
    /**
     * Lance l'interface textuelle sur le terminal
     */

    public static void main(String[] args){
        InterfaceTextuelle interfaceTextuelle=new InterfaceTextuelle();
        interfaceTextuelle.demarrer();
    }
}
package fernandog.tcc;

public class TabelaFitness {
    public static final double fitAvancarNivel = 100;
    public static final double fitEliminarInimigo = 50;
    public static final double fitColetarItem = 15;
    public static final double fitModColetarMoedas = 5;
    public static final double fitExplorarTile = 0.02; //Considerando um quadrado 5x5 como 1 de fitness
    public static final double fitModDano = 0;
    public static final double fitModVidaRecuperada = 1;
    public static final double fitModVidaPerdida = 0; //Preciso fazer eles reagirem de alguma fora se aventurar ser livres tomar riscos
    public static final double fitUsarPocaoVida = -10;
    public static final double fitPisarArmadilha = -25;
    public static final double fitMorrer = -100;
}

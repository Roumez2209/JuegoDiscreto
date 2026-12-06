package com.graphsyndicate.domain.map;

/*This class works as a form to represent in constants all the elements contained inside V
* Wich represents all the vortex of the map */
public enum Vertex {

    //V={START,ROULETTE,POKER,BLACKJACK,ORACLE,BONUS}

    START("Estas en el Inicio"),                        //Ordinal 0
    ROULETTE("Estas en la mesa Ruleta"),                //Ordinal 1
    POKER("Estas en la mesa Poker"),                    //Ordinal 2
    BLACKJACK("Estas en la mesa Blackjack"),            //Ordinal 3
    ORACLE("Estas en la mesa Oraculo"),                 //Ordinal 4
    SLOT("Estas en el bonus Tragamonedas");             //Ordinal 5


    private final String vertexDesc;
    Vertex(String vertexDesc){this.vertexDesc = vertexDesc;}

    public String getVertexDesc() {return vertexDesc;}
}

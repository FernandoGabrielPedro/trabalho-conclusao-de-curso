package jneat.core;

public record NodeGene(int id, NodeType type) {
    public NodeGene copy() {
        return new NodeGene(this.id, this.type);
    }
//    public NodeGene() {this(0, NodeType.HIDDEN);}
}

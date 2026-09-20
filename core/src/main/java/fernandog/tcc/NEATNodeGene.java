package fernandog.tcc;

import jneat.core.NodeGene;
import jneat.core.NodeType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NEATNodeGene {
    public int id;
    public NodeType type;

    public static NEATNodeGene recordToClass(NodeGene gene) {
        return new NEATNodeGene(gene.id(), gene.type());
    }

    public static NodeGene classToRecord(NEATNodeGene gene) {
        return new NodeGene(gene.id, gene.type);
    }
}

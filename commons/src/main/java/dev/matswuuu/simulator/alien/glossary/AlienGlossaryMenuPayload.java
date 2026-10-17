package dev.matswuuu.simulator.alien.glossary;

import dev.matswuuu.simulator.glossary.GlossaryMenuPayload;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class AlienGlossaryMenuPayload extends GlossaryMenuPayload {

    public static final String REQUEST_ALIEN_GLOSSARY = "sim:req-gl-alien";
    public static final String RESPONSE_ALIEN_GLOSSARY = "sim:res-gl-alien";

    private List<AlienObjectData> alienObjects;

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class AlienObjectData extends GlossaryMenuPayload.ObjectData {

        private BigNumber productionAmount;
        private int maxTier;
        private int maxEvolutions;

    }

}

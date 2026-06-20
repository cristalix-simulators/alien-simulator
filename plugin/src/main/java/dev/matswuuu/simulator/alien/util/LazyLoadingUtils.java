package dev.matswuuu.simulator.alien.util;

import dev.matswuuu.simulator.game.GameObject;
import gg.cristalix.wada.component.indicator.data.Indicator;
import lombok.experimental.UtilityClass;

import java.util.Collections;
import java.util.List;

@UtilityClass
public class LazyLoadingUtils {

    public <T> List<T> getBatch(List<T> list, int batchSize, int offset) {
        if (offset >= list.size()) {
            return Collections.emptyList();
        }
        int toIndex = Math.min(offset + batchSize, list.size());
        return list.subList(offset, toIndex);
    }

}

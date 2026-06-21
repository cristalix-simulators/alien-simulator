package dev.matswuuu.simulator.alien.util;

import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.scrollview.type.LazyVerticalScrollView;
import lombok.experimental.UtilityClass;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

@UtilityClass
public class ScrollViewUtils {

    public void configureLazyLoading(LazyVerticalScrollView<?> scroll,
                                     BooleanSupplier hasMoreData,
                                     IntSupplier loadedCount,
                                     IntConsumer loadMore) {
        scroll.setHasMoreData(() -> {
            boolean has = hasMoreData.getAsBoolean();
            scroll.getLoadingElement().setEnabled(has);
            return has;
        });
        scroll.setOnLoadMore(() -> loadMore.accept(loadedCount.getAsInt()));
    }

    public void finishLoadingIfActive(LazyVerticalScrollView<?> scroll) {
        if (scroll.isLoading()) {
            scroll.finishLoading();
        }
    }

    public void prepareLoading(LazyVerticalScrollView<?> scroll, AbstractElement<?> emptyElement) {
        if (emptyElement != null) {
            emptyElement.setEnabled(false);
        }
        scroll.setEnabled(true);
    }

    public void renderLoadedChildren(LazyVerticalScrollView<?> scroll, List<AbstractElement<?>> elements) {
        scroll.clearChildren();
        if (scroll.isLoading()) {
            scroll.onBatchReceived(elements);
        } else {
            scroll.addChild(elements);
        }
    }

    public void updateLazyState(LazyVerticalScrollView<?> scroll,
                                AbstractElement<?> emptyElement,
                                boolean hasMoreData,
                                boolean empty) {
        scroll.getLoadingElement().setEnabled(hasMoreData);
        if (emptyElement != null) {
            emptyElement.setEnabled(empty);
        }
        scroll.setEnabled(!empty);
    }

    public void resetLazyLoading(LazyVerticalScrollView<?> scroll, AbstractElement<?> emptyElement) {
        scroll.clearChildren();
        scroll.finishLoading();
        scroll.setEnabled(true);
        if (emptyElement != null) {
            emptyElement.setEnabled(false);
        }
    }

    public void manualLoading(LazyVerticalScrollView<?> scroll) {
        scroll.setEnabled(true);
        scroll.manualLoading();
    }

}

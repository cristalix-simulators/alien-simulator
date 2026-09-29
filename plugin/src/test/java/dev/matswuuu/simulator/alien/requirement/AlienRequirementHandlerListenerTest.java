package dev.matswuuu.simulator.alien.requirement;

import dev.matswuuu.simulator.alien.requirement.config.ApplyEvoliteRequirement;
import dev.matswuuu.simulator.alien.requirement.config.GrowAlienRequirement;
import dev.matswuuu.simulator.alien.requirement.config.MergeAlienRequirement;
import dev.matswuuu.simulator.alien.requirement.config.MineOreRequirement;
import dev.matswuuu.simulator.alien.requirement.config.PlaceEggRequirement;
import dev.matswuuu.simulator.alien.requirement.config.RecycleOreRequirement;
import dev.matswuuu.simulator.alien.requirement.handler.ApplyEvoliteRequirementHandler;
import dev.matswuuu.simulator.alien.requirement.handler.GrowAlienRequirementHandler;
import dev.matswuuu.simulator.alien.requirement.handler.MergeAlienRequirementHandler;
import dev.matswuuu.simulator.alien.requirement.handler.MineOreRequirementHandler;
import dev.matswuuu.simulator.alien.requirement.handler.PlaceEggRequirementHandler;
import dev.matswuuu.simulator.alien.requirement.handler.RecycleOreRequirementHandler;
import dev.matswuuu.simulator.alien.requirement.listener.ApplyEvoliteGuideRequirementListener;
import dev.matswuuu.simulator.alien.requirement.listener.GrowAlienGuideRequirementListener;
import dev.matswuuu.simulator.alien.requirement.listener.MergeAlienGuideRequirementListener;
import dev.matswuuu.simulator.alien.requirement.listener.MineOreGuideRequirementListener;
import dev.matswuuu.simulator.alien.requirement.listener.PlaceEggGuideRequirementListener;
import dev.matswuuu.simulator.alien.requirement.listener.RecycleOreGuideRequirementListener;
import dev.matswuuu.simulator.battlepass.BattlePassRequirementContext;
import dev.matswuuu.simulator.battlepass.PlayerBattlePassStore;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuestCategory;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.QuestRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.AwakeObjectRequirement;
import dev.matswuuu.simulator.requirement.config.BuyShopProductRequirement;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The alien handlers and listeners lean entirely on generic-type reflection: {@code AbstractRequirementHandler}
 * reads the owned requirement type out of the second type argument of the concrete handler, and
 * {@code AbstractRequirementListener.Delegate} reads the handled context out of its interface. A wrong
 * type argument therefore does not fail to compile - it makes the handler invisible at runtime, so these
 * tests pin the resolution down instead of trusting it.
 */
class AlienRequirementHandlerListenerTest {

    private final RequirementService requirementService = new RequirementService();
    private final RecordingGuideDelegate guideDelegate = new RecordingGuideDelegate(List.of());

    @BeforeEach
    void setUp() {
        // Mirrors the registration in AlienSimulatorModule: the three shared context delegates, because the
        // alien requirement types are referenced by the guide, the quests and the battle pass alike.
        requirementService.registerHandler(new GrowAlienRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new PlaceEggRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new MergeAlienRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new MineOreRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new RecycleOreRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new ApplyEvoliteRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
        }});

        requirementService.registerListener(new GrowAlienGuideRequirementListener() {{
            addDelegate(guideDelegate);
        }});
        requirementService.registerListener(new PlaceEggGuideRequirementListener() {{
            addDelegate(guideDelegate);
        }});
        requirementService.registerListener(new MergeAlienGuideRequirementListener() {{
            addDelegate(guideDelegate);
        }});
        requirementService.registerListener(new MineOreGuideRequirementListener() {{
            addDelegate(guideDelegate);
        }});
        requirementService.registerListener(new RecycleOreGuideRequirementListener() {{
            addDelegate(guideDelegate);
        }});
        requirementService.registerListener(new ApplyEvoliteGuideRequirementListener() {{
            addDelegate(guideDelegate);
        }});
    }

    private static List<Requirement> alienRequirements() {
        return List.of(
                new GrowAlienRequirement(),
                new PlaceEggRequirement(),
                new MergeAlienRequirement(),
                new MineOreRequirement(),
                new RecycleOreRequirement(),
                new ApplyEvoliteRequirement());
    }

    private static SimulatorPlayer playerWithProgress(String requirementId, double progress) {
        GuideState guideState = mock(GuideState.class);
        when(guideState.getProgress(requirementId)).thenReturn(new BigNumber(progress));
        SimulatorPlayer simulatorPlayer = mock(SimulatorPlayer.class);
        when(simulatorPlayer.getGuideState()).thenReturn(guideState);
        return simulatorPlayer;
    }

    @Test
    @DisplayName("every alien handler resolves on the guide, quest and battle pass contexts")
    void handlersResolveOnEverySharedContext() {
        for (Requirement requirement : alienRequirements()) {
            requirement.setId(requirement.getClass().getSimpleName());

            assertDoesNotThrow(
                    () -> requirementService.findHandler(new GuideRequirementContext(null), requirement),
                    "guide context must resolve %s".formatted(requirement.getClass().getSimpleName()));
            assertDoesNotThrow(
                    () -> requirementService.findHandler(new QuestRequirementContext(null, null), requirement),
                    "quest context must resolve %s".formatted(requirement.getClass().getSimpleName()));
            assertDoesNotThrow(
                    () -> requirementService.findHandler(new BattlePassRequirementContext(null), requirement),
                    "battle pass context must resolve %s".formatted(requirement.getClass().getSimpleName()));
        }
    }

    @Test
    @DisplayName("alien handlers stay out of the way of requirement types they do not own")
    void handlersIgnoreForeignRequirementTypes() {
        GuideRequirementContext context = new GuideRequirementContext(null);
        AwakeObjectRequirement foreign = new AwakeObjectRequirement();
        foreign.setId("awake-object");

        // No alien handler may claim it: findHandler throws when nothing supports the pair, and a
        // wrongly widened type argument would silently return an alien handler here instead.
        assertThrows(IllegalStateException.class, () -> requirementService.findHandler(context, foreign));
    }

    @Test
    @DisplayName("handler reports the configured quantity and the guide progress as completed")
    void handlerReadsQuantityAndProgressesThroughTheGuideDelegate() {
        MineOreRequirement requirement = new MineOreRequirement();
        requirement.setId("mine-ore");
        requirement.setQuantity(new BigNumber(150));
        GuideRequirementContext context =
                new GuideRequirementContext(playerWithProgress("mine-ore", 30));

        RequirementHandler<GuideRequirementContext, MineOreRequirement> handler =
                requirementService.findHandler(context, requirement);

        assertEquals(150.0, handler.getRequired(requirement).toDouble());
        assertEquals(30.0, handler.getCompleted(context, requirement).toDouble());
        assertEquals("Добудьте руду", handler.getDescription(context, requirement).getDisplayName());
        assertEquals("30 из 150", handler.getDescription(context, requirement).getInfo());
    }

    @Test
    @DisplayName("handler resolves the progress of the context it was asked about")
    void handlerDelegatesPerContext() {
        PlaceEggRequirement requirement = new PlaceEggRequirement();
        requirement.setId("place-egg");
        requirement.setQuantity(new BigNumber(50));
        GuideRequirementContext guideContext =
                new GuideRequirementContext(playerWithProgress("place-egg", 12));

        assertEquals(12.0, requirementService.getCompleted(guideContext, requirement).toDouble());
    }

    @Test
    @DisplayName("callListeners advances only the requirement type that was reported")
    void callListenersDoesNotCrossCountBetweenAlienTypes() {
        // A single guide stage can hold several alien requirement types at once (guide.yml does exactly
        // that), so every listener is invoked for every event. Only the reported type may advance.
        GrowAlienRequirement grow = new GrowAlienRequirement();
        grow.setId("grow-alien");
        PlaceEggRequirement place = new PlaceEggRequirement();
        place.setId("place-egg");

        RecordingGuideDelegate delegate = new RecordingGuideDelegate(List.of(grow, place));
        GuideRequirementContext context = new GuideRequirementContext(null);
        requirementService.registerListener(new GrowAlienGuideRequirementListener() {{
            addDelegate(delegate);
        }});
        requirementService.registerListener(new PlaceEggGuideRequirementListener() {{
            addDelegate(delegate);
        }});

        requirementService.callListeners(context, PlaceEggRequirement.class,
                new RequirementListener.Context(Map.of(PlaceEggRequirement.QUANTITY, new BigNumber(1))));

        assertEquals(List.of("place-egg"), delegate.progressedIds(),
                "placing an egg must not complete the grow-alien step of the same stage");
    }

    @Test
    @DisplayName("an unrelated requirement event that reuses the quantity key changes nothing")
    void callListenersIgnoresForeignEventsSharingTheQuantityKey() {
        // core's ShopService reports BuyShopProductRequirement with a "quantity" key. Because all six alien
        // requirements used to share that one key, a shop purchase silently fed the alien guide steps.
        GrowAlienRequirement grow = new GrowAlienRequirement();
        grow.setId("grow-alien");

        RecordingGuideDelegate delegate = new RecordingGuideDelegate(List.of(grow));
        requirementService.registerListener(new GrowAlienGuideRequirementListener() {{
            addDelegate(delegate);
        }});

        requirementService.callListeners(new GuideRequirementContext(null),
                BuyShopProductRequirement.class,
                new RequirementListener.Context(Map.of(BuyShopProductRequirement.QUANTITY, new BigNumber(7))));

        assertTrue(delegate.progressedIds().isEmpty(),
                "a shop purchase must not add guide progress to alien requirements");
    }

    @Test
    @DisplayName("getDescription renders a quest requirement from quest progress, not guide progress")
    void handlerDescribesQuestRequirementFromItsOwnContext() {
        MineOreRequirement requirement = new MineOreRequirement();
        requirement.setId("mine-ore");
        requirement.setQuantity(new BigNumber(10));
        QuestRequirementContext questContext = new QuestRequirementContext(null, null);

        // The handlers resolve a quest context through the quest delegate, so the description has to be
        // reachable with that context type too - not just through the guide one.
        assertDoesNotThrow(() -> requirementService.getDescription(questContext, requirement));
        assertEquals("Добудьте руду", requirementService.getDescription(questContext, requirement).getDisplayName());
        assertEquals("0 из 10", requirementService.getDescription(questContext, requirement).getInfo());
    }

    @Test
    @DisplayName("getDescription renders a battle pass requirement from battle pass progress")
    void handlerDescribesBattlePassRequirementFromItsOwnContext() {
        PlaceEggRequirement requirement = new PlaceEggRequirement();
        requirement.setId("place-egg");
        requirement.setQuantity(new BigNumber(50));
        SimulatorPlayer simulatorPlayer = mock(SimulatorPlayer.class);
        when(simulatorPlayer.getBattlePassStore()).thenReturn(new PlayerBattlePassStore());
        BattlePassQuestCategory category = new BattlePassQuestCategory();
        category.setId("daily");
        BattlePassRequirementContext battlePassContext =
                new BattlePassRequirementContext(simulatorPlayer, category, null);

        assertDoesNotThrow(() -> requirementService.getDescription(battlePassContext, requirement));
        assertEquals("Поместите яйцо в инкубатор",
                requirementService.getDescription(battlePassContext, requirement).getDisplayName());
        assertEquals("0 из 50", requirementService.getDescription(battlePassContext, requirement).getInfo());
    }

    @Test
    @DisplayName("listener adds progress for its own requirement type only")
    void listenerIgnoresForeignRequirementTypes() {
        GrowAlienRequirement grow = new GrowAlienRequirement();
        grow.setId("grow-alien");
        PlaceEggRequirement place = new PlaceEggRequirement();
        place.setId("place-egg");

        RecordingGuideDelegate delegate = new RecordingGuideDelegate(List.of(grow, place));
        GrowAlienGuideRequirementListener listener = new GrowAlienGuideRequirementListener();
        listener.addDelegate(delegate);

        listener.onCompleted(new GuideRequirementContext(null), GrowAlienRequirement.class,
                quantityContext(new BigNumber(2)));

        assertEquals(List.of("grow-alien"), delegate.progressedIds());
    }

    @Test
    @DisplayName("listener forwards the exact count to every matching requirement")
    void listenerForwardsCountToDelegate() {
        GrowAlienRequirement first = new GrowAlienRequirement();
        first.setId("first");
        GrowAlienRequirement second = new GrowAlienRequirement();
        second.setId("second");

        RecordingGuideDelegate delegate = new RecordingGuideDelegate(List.of(first, second));
        GrowAlienGuideRequirementListener listener = new GrowAlienGuideRequirementListener();
        listener.addDelegate(delegate);
        GuideRequirementContext context = new GuideRequirementContext(null);

        listener.onCompleted(context, GrowAlienRequirement.class, quantityContext(new BigNumber(7)));

        assertEquals(List.of("first", "second"), delegate.progressedIds());
        assertEquals(2, delegate.counts().size());
        assertTrue(delegate.counts().stream().allMatch(count -> count.toDouble() == 7.0));
    }

    @Test
    @DisplayName("listener without a count in the context adds no progress")
    void listenerIgnoresMissingCount() {
        GrowAlienRequirement grow = new GrowAlienRequirement();
        grow.setId("grow-alien");

        RecordingGuideDelegate delegate = new RecordingGuideDelegate(List.of(grow));
        GrowAlienGuideRequirementListener listener = new GrowAlienGuideRequirementListener();
        listener.addDelegate(delegate);

        listener.onCompleted(new GuideRequirementContext(null), GrowAlienRequirement.class,
                new RequirementListener.Context(Map.of()));

        assertTrue(delegate.progressedIds().isEmpty());
    }

    @Test
    @DisplayName("a registered listener only claims the guide context it has a delegate for")
    void listenerClaimsOnlyDelegatedContexts() {
        GrowAlienGuideRequirementListener listener = new GrowAlienGuideRequirementListener();
        listener.addDelegate(guideDelegate);

        assertTrue(listener.supports(new GuideRequirementContext(null)));
        assertFalse(listener.supports(new QuestRequirementContext(null, null)));
        assertFalse(listener.supports(new BattlePassRequirementContext(null)));
    }

    private static RequirementListener.Context quantityContext(BigNumber quantity) {
        return new RequirementListener.Context(Map.of(GrowAlienRequirement.QUANTITY, quantity));
    }

    /**
     * Names GuideRequirementContext directly in the interface: the delegate resolves its context through the
     * first parameterized interface of the runtime class, so an intermediate generic layer would erase the
     * type argument and blow up GenericUtils.
     */
    private static final class RecordingGuideDelegate
            implements AbstractRequirementListener.Delegate<GuideRequirementContext> {

        private final Collection<Requirement> requirements;
        private final List<String> progressed = new ArrayList<>();
        private final List<BigNumber> counts = new ArrayList<>();

        private RecordingGuideDelegate(Collection<Requirement> requirements) {
            this.requirements = requirements;
        }

        @Override
        public Collection<Requirement> getRequirements(GuideRequirementContext context) {
            return requirements;
        }

        @Override
        public void addProgress(GuideRequirementContext context,
                                Requirement requirement,
                                BigNumber count) {
            progressed.add(requirement.getId());
            counts.add(count);
        }

        private List<String> progressedIds() {
            return progressed;
        }

        private List<BigNumber> counts() {
            return counts;
        }

    }

}

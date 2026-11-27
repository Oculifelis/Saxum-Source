package com.oculifelis.saxum.item;

import com.fundamentum.guide.book.GuideBooks;
import com.fundamentum.port.FId;
import com.oculifelis.saxum.Saxum;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The Field Journal opens its guide book. Its rock pages fill as samples are picked up. */
public class FieldJournalItem extends Item {
    public static final FId BOOK = FId.of(Saxum.MODID, "field_journal");

    public FieldJournalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) GuideBooks.open(BOOK);
        return InteractionResult.SUCCESS;
    }
}

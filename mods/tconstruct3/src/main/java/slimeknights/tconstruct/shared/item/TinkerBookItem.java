package slimeknights.tconstruct.shared.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.client.book.BookScreenOpener;
import slimeknights.mantle.item.AbstractBookItem;

import java.util.function.Function;

/**
 * Tinkers' books. Teil 27g: the item; the books themselves ({@code library/client/book/TinkerBook}, Teil 27k) set
 * {@link #books} on the client (CommonsClientEvents), the server keeps the empty default.
 */
public class TinkerBookItem extends AbstractBookItem {
  /** Book for each type, set by the client (Teil 27k) */
  public static Function<BookType, BookScreenOpener> books = type -> TinkerBookItem.NO_BOOK;
  private static final BookScreenOpener NO_BOOK = new BookScreenOpener() {
    @Override
    public void openGui(InteractionHand hand, ItemStack stack) {}

    @Override
    public void openGui(int slot, ItemStack stack) {}

    @Override
    public void openGui(net.minecraft.core.BlockPos pos, ItemStack stack) {}
  };

  private final BookType bookType;
  public TinkerBookItem(Properties props, BookType bookType) {
    super(props);
    this.bookType = bookType;
  }

  @Override
  public BookScreenOpener getBook(ItemStack stack) {
    return books.apply(bookType);
  }

  /** Simple enum to allow selecting the book on the client */
  public enum BookType {
    MATERIALS_AND_YOU,
    PUNY_SMELTING,
    MIGHTY_SMELTING,
    TINKERS_GADGETRY,
    FANTASTIC_FOUNDRY,
    ENCYCLOPEDIA
  }
}

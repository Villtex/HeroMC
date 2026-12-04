package slimeknights.mantle.command.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import slimeknights.mantle.client.book.BookLoader;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.command.MantleCommand;

/**
 * A command for different book operations.
 * Port (Teil 27c): only {@code open} is kept. {@code export_images} and {@code export_html} rendered every page into an
 * offscreen framebuffer with the immediate-mode renderer of 1.20.1, which 26.3 no longer has (developer tool only).
 */
public class BookCommand {
  private static final String BOOK_NOT_FOUND = "command.mantle.book_test.not_found";

  /**
   * Registers this sub command with the root command
   * @param subCommand  Command builder
   */
  public static void register(LiteralArgumentBuilder<CommandSourceStack> subCommand) {
    subCommand.requires(source -> MantleCommand.hasPermission(source, MantleCommand.PERMISSION_GAME_COMMANDS) && source.getEntity() instanceof AbstractClientPlayer)
      .then(Commands.literal("open")
        .then(Commands.argument("id", IdentifierArgument.id()).suggests(MantleClientCommand.REGISTERED_BOOKS)
          .executes(context -> openBook(context, ""))
          // Port (T6): optional start page "<section>.<page>", e.g. to look at one page while testing
          .then(Commands.argument("page", com.mojang.brigadier.arguments.StringArgumentType.string())
            .executes(context -> openBook(context, com.mojang.brigadier.arguments.StringArgumentType.getString(context, "page"))))));
  }

  /**
   * Opens the specified book
   * @param context  Command context
   * @return  Integer return
   */
  private static int openBook(CommandContext<CommandSourceStack> context, String page) {
    Identifier book = IdentifierArgument.getId(context, "id");

    BookData bookData = BookLoader.getBook(book);
    if(bookData != null) {
      // Delay execution to ensure chat window is closed
      Minecraft.getInstance().schedule(() ->
        bookData.openGui(Component.literal("Book"), page, null, null)
      );
    } else {
      bookNotFound(book);
      return 1;
    }

    return 0;
  }

  public static void bookNotFound(Identifier book) {
    Player player = Minecraft.getInstance().player;
    if (player != null) {
      player.sendSystemMessage(Component.translatable(BOOK_NOT_FOUND, book).withStyle(ChatFormatting.RED));
    }
  }
}

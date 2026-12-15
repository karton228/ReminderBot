package org.example;

import org.example.model.Reminder;
import org.example.repository.ReminderRepository;
import org.example.repository.SqliteReminderRepository;
import org.example.service.ReminderService;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageReplyMarkup;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.ArrayList;
import java.util.List;

/**
 * Класс для работы с телеграмм API
 */
public class TgBot extends TelegramLongPollingBot
        implements ReminderService.Notifier {

    private final String botUserName;
    private final BotLogic botLogic;
    private final ReminderService reminderService;

    /**
     * Конструктор тгбот
     *
     * @param botUserName имя бота
     * @param token       токен бота
     */
    public TgBot(String botUserName, String token) {
        super(token);
        this.botUserName = botUserName;

        ReminderRepository repository =
                new SqliteReminderRepository("reminders.db");

        this.reminderService = new ReminderService(repository, this);
        this.botLogic = new BotLogic(reminderService);
    }

    /**
     * геттер имя бота
     *
     * @return клянусь имя бота возвращает
     */
    @Override
    public String getBotUsername() {
        return botUserName;
    }

    @Override
    public void notify(long chatId, String text) {
        sendMessage(text, chatId);
    }

    /**
     * Отправляет сработавшее напоминание вместе с кнопками действий.
     *
     * @param reminder сработавшее напоминание
     */
    @Override
    public void notifyReminder(Reminder reminder) {
        SendMessage message = new SendMessage();

        message.setChatId(reminder.getChatId());
        message.setText("⏰ Напоминание: " + reminder.getText());
        message.setReplyMarkup(createReminderKeyboard(reminder.getId()));

        try {
            execute(message);
        } catch (TelegramApiException e) {
            throw new RuntimeException(
                    "Ошибка отправки напоминания в Telegram", e
            );
        }
    }

    /**
     * Создаёт клавиатуру с кнопками «Отложить» и «Окей, удалить».
     *
     * @param id идентификатор напоминания
     * @return клавиатура с кнопками
     */
    private InlineKeyboardMarkup createReminderKeyboard(Long id) {
        InlineKeyboardButton postponeButton = new InlineKeyboardButton();
        postponeButton.setText("⏰ Отложить");
        postponeButton.setCallbackData("postpone|" + id);

        InlineKeyboardButton completeButton = new InlineKeyboardButton();
        completeButton.setText("✅ Окей, удалить");
        completeButton.setCallbackData("complete|" + id);

        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        rows.add(List.of(postponeButton));
        rows.add(List.of(completeButton));

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);

        return keyboard;
    }

    /**
     * Создаёт клавиатуру для выбора времени отсрочки.
     *
     * @param id идентификатор напоминания
     * @return клавиатура с вариантами отсрочки
     */
    private InlineKeyboardMarkup createSnoozeKeyboard(Long id) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        List<InlineKeyboardButton> buttons = new ArrayList<>();

        for (int minutes : new int[]{5, 10, 15}) {
            InlineKeyboardButton button = new InlineKeyboardButton();
            button.setText(minutes + " минут");
            button.setCallbackData("snooze|" + id + "|" + minutes);
            buttons.add(button);
        }

        rows.add(buttons);

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);

        return keyboard;
    }

    /**
     * Метод для обработки и принятия событий телеграмма 0_0
     *
     * @param update Update received
     */
    @Override
    public void onUpdateReceived(Update update) {

        // Сначала проверяем нажатия Inline-кнопок
        if (update.hasCallbackQuery()) {
            handleCallback(update.getCallbackQuery());
            return;
        }

        if (update.getMessage() == null) {
            return;
        }

        Message message = update.getMessage();

        if (!message.hasText()) {
            return;
        }

        String text = message.getText();   // текст = это текст
        long chatId = message.getChatId(); // чат айди = юзернейм пользователя
        String answer = botLogic.makeMessage(text, chatId);

        if (answer != null && !answer.isBlank()) {
            sendMessage(answer, chatId);
        } else {
            System.err.println("не сформировал ответ на " + text);
        }
    }

    /**
     * Обрабатывает нажатия кнопок под напоминанием.
     *
     * @param callbackQuery данные о нажатой кнопке
     */
    private void handleCallback(CallbackQuery callbackQuery) {
        if (callbackQuery.getMessage() == null
                || callbackQuery.getData() == null) {
            answerCallback(callbackQuery.getId(), "Не удалось обработать нажатие.");
            return;
        }

        long chatId = callbackQuery.getMessage().getChatId();
        String[] parts = callbackQuery.getData().split("\\|");

        try {
            Long id = Long.parseLong(parts[1]);

            switch (parts[0]) {
                case "postpone":
                    editKeyboard(
                            chatId,
                            callbackQuery.getMessage().getMessageId(),
                            createSnoozeKeyboard(id)
                    );
                    answerCallback(callbackQuery.getId(), "Выбери время отсрочки.");
                    break;

                case "snooze":
                    if (parts.length != 3) {
                        answerCallback(callbackQuery.getId(), "Некорректный запрос.");
                        return;
                    }

                    int minutes = Integer.parseInt(parts[2]);

                    if (reminderService.snooze(id, chatId, minutes)) {
                        removeKeyboard(
                                chatId,
                                callbackQuery.getMessage().getMessageId()
                        );
                        answerCallback(
                                callbackQuery.getId(),
                                "Напоминание отложено на " + minutes + " минут."
                        );
                    } else {
                        answerCallback(
                                callbackQuery.getId(),
                                "Не удалось отложить напоминание."
                        );
                    }
                    break;

                case "complete":
                    if (reminderService.complete(id, chatId)) {
                        removeKeyboard(
                                chatId,
                                callbackQuery.getMessage().getMessageId()
                        );
                        answerCallback(
                                callbackQuery.getId(),
                                "Напоминание удалено. Отлично!"
                        );
                    } else {
                        answerCallback(
                                callbackQuery.getId(),
                                "Не удалось удалить напоминание."
                        );
                    }
                    break;

                default:
                    answerCallback(callbackQuery.getId(), "Неизвестная команда.");
            }

        } catch (NumberFormatException | IndexOutOfBoundsException e) {
            answerCallback(callbackQuery.getId(), "Некорректные данные кнопки.");
        }
    }

    /**
     * Отвечает Telegram на нажатие Inline-кнопки.
     *
     * @param callbackId идентификатор callback-запроса
     * @param text текст ответа
     */
    private void answerCallback(String callbackId, String text) {
        AnswerCallbackQuery answer = new AnswerCallbackQuery();
        answer.setCallbackQueryId(callbackId);
        answer.setText(text);

        try {
            execute(answer);
        } catch (TelegramApiException e) {
            System.err.println("Ошибка ответа на нажатие кнопки: " + e.getMessage());
        }
    }

    /**
     * Изменяет клавиатуру под сообщением.
     *
     * @param chatId идентификатор чата
     * @param messageId идентификатор сообщения
     * @param keyboard новая клавиатура
     */
    private void editKeyboard(
            long chatId,
            Integer messageId,
            InlineKeyboardMarkup keyboard
    ) {
        EditMessageReplyMarkup edit = new EditMessageReplyMarkup();
        edit.setChatId(chatId);
        edit.setMessageId(messageId);
        edit.setReplyMarkup(keyboard);

        try {
            execute(edit);
        } catch (TelegramApiException e) {
            System.err.println("Ошибка изменения кнопок: " + e.getMessage());
        }
    }

    /**
     * Убирает кнопки под сообщением после выполнения действия.
     *
     * @param chatId идентификатор чата
     * @param messageId идентификатор сообщения
     */
    private void removeKeyboard(long chatId, Integer messageId) {
        InlineKeyboardMarkup emptyKeyboard = new InlineKeyboardMarkup();
        emptyKeyboard.setKeyboard(new ArrayList<>());

        editKeyboard(chatId, messageId, emptyKeyboard);
    }

    /**
     * Метод для отправки ответного сообщения
     *
     * @param answer ответ
     * @param chatId юзернейм пользователя
     */
    public void sendMessage(String answer, long chatId) {
        SendMessage reply = new SendMessage();
        reply.setChatId(chatId);
        reply.setText(answer);

        try {
            execute(reply);
        } catch (TelegramApiException err) {
            System.err.println("Ошибка: " + err.getMessage());
        }
    }

    public ReminderService getReminderService() {
        return reminderService;
    }
}

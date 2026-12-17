package org.example;

import org.example.model.Reminder;
import org.example.repository.ReminderRepository;
import org.example.repository.SqliteReminderRepository;
import org.example.service.ReminderScheduler;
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

public class TgBot extends TelegramLongPollingBot
        implements ReminderService.Notifier {

    private final String botUserName;
    private final BotLogic botLogic;
    private final ReminderService reminderService;
    private final ReminderScheduler scheduler;

    public TgBot(String botUserName, String token) {
        super(token);
        this.botUserName = botUserName;

        ReminderRepository repository =
                new SqliteReminderRepository("reminders.db");

        this.reminderService = new ReminderService(repository, this);
        this.botLogic = new BotLogic(reminderService);
        this.scheduler = new ReminderScheduler(reminderService);
        this.scheduler.start();
    }

    @Override
    public String getBotUsername() {
        return botUserName;
    }

    @Override
    public void notify(long chatId, String text) {
        sendMessage(text, chatId);
    }

    @Override
    public void notifyReminder(Reminder reminder) {
        SendMessage message = new SendMessage();

        message.setChatId(reminder.getChatId());
        message.setText("⏰ Напоминание: " + reminder.getText());
        message.setReplyMarkup(createReminderKeyboard(reminder));

        try {
            execute(message);
        } catch (TelegramApiException e) {
            throw new RuntimeException(
                    "Ошибка отправки напоминания в Telegram", e
            );
        }
    }

    private InlineKeyboardMarkup createReminderKeyboard(Reminder reminder) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        InlineKeyboardButton postponeButton = new InlineKeyboardButton();
        postponeButton.setText("⏰ Отложить");
        postponeButton.setCallbackData("postpone|" + reminder.getId());
        rows.add(List.of(postponeButton));

        InlineKeyboardButton completeButton = new InlineKeyboardButton();
        completeButton.setText("✅ Окей, удалить");
        completeButton.setCallbackData("complete|" + reminder.getId());
        rows.add(List.of(completeButton));

        if (reminder.isRepeating() && reminder.getSeriesId() != null) {
            InlineKeyboardButton cancelSeriesButton = new InlineKeyboardButton();
            cancelSeriesButton.setText("❌ Отменить серию");
            cancelSeriesButton.setCallbackData("cancelSeries|" + reminder.getSeriesId());
            rows.add(List.of(cancelSeriesButton));
        }

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);
        return keyboard;
    }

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

    @Override
    public void onUpdateReceived(Update update) {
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

        String text = message.getText();
        long chatId = message.getChatId();
        String answer = botLogic.makeMessage(text, chatId);

        if (answer != null && !answer.isBlank()) {
            sendMessage(answer, chatId);
        } else {
            System.err.println("не сформировал ответ на " + text);
        }
    }

    private void handleCallback(CallbackQuery callbackQuery) {
        if (callbackQuery.getMessage() == null
                || callbackQuery.getData() == null) {
            answerCallback(callbackQuery.getId(), "Не удалось обработать нажатие.");
            return;
        }

        long chatId = callbackQuery.getMessage().getChatId();
        String[] parts = callbackQuery.getData().split("\\|");

        try {
            switch (parts[0]) {
                case "postpone": {
                    Long id = Long.parseLong(parts[1]);
                    editKeyboard(
                            chatId,
                            callbackQuery.getMessage().getMessageId(),
                            createSnoozeKeyboard(id)
                    );
                    answerCallback(callbackQuery.getId(), "Выбери время отсрочки.");
                    break;
                }

                case "snooze": {
                    if (parts.length != 3) {
                        answerCallback(callbackQuery.getId(), "Некорректный запрос.");
                        return;
                    }
                    Long id = Long.parseLong(parts[1]);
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
                }

                case "complete": {
                    Long id = Long.parseLong(parts[1]);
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
                }

                case "cancelSeries": {
                    Long seriesId = Long.parseLong(parts[1]);
                    if (reminderService.cancelSeries(chatId, seriesId)) {
                        removeKeyboard(
                                chatId,
                                callbackQuery.getMessage().getMessageId()
                        );
                        answerCallback(
                                callbackQuery.getId(),
                                "Серия напоминаний отменена."
                        );
                    } else {
                        answerCallback(
                                callbackQuery.getId(),
                                "Не удалось отменить серию."
                        );
                    }
                    break;
                }

                default:
                    answerCallback(callbackQuery.getId(), "Неизвестная команда.");
            }

        } catch (NumberFormatException | IndexOutOfBoundsException e) {
            answerCallback(callbackQuery.getId(), "Некорректные данные кнопки.");
        }
    }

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

    private void removeKeyboard(long chatId, Integer messageId) {
        InlineKeyboardMarkup emptyKeyboard = new InlineKeyboardMarkup();
        emptyKeyboard.setKeyboard(new ArrayList<>());
        editKeyboard(chatId, messageId, emptyKeyboard);
    }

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
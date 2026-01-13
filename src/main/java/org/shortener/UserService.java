package org.shortener;

import org.shortener.exceptions.InvalidCredentialsException;
import org.shortener.exceptions.UserAlreadyExistsException;
import org.shortener.exceptions.UserNotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.CollectionType;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class UserService {
    private final Map<String, User> usersByUsername;
    private final Config config;
    private final String jsonStorageFile;
    private final ObjectMapper objectMapper;

    public UserService() {
        this.usersByUsername = new HashMap<>();
        this.config = Config.getInstance();
        this.jsonStorageFile = config.getUsersJsonFile();
        this.objectMapper = new ObjectMapper();

        try {
            loadFromJson();
        } catch (IOException e) {
            System.out.println("Не удалось загрузить данные пользователей из JSON файла: " + e.getMessage());
        }
    }

    public User register(String username, String password) 
            throws UserAlreadyExistsException, IllegalArgumentException {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Имя пользователя не может быть пустым");
        }
        
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Пароль не может быть пустым");
        }

        if (password.length() < 3) {
            throw new IllegalArgumentException("Пароль должен содержать минимум 3 символа");
        }

        username = username.trim().toLowerCase();

        if (usersByUsername.containsKey(username)) {
            throw new UserAlreadyExistsException("Пользователь с именем '" + username + "' уже существует");
        }

        User user = new User(username, password);
        
        usersByUsername.put(username, user);
        
        autoSave();
        return user;
    }

    public User login(String username, String password) 
            throws UserNotFoundException, InvalidCredentialsException {
        if (username == null || username.trim().isEmpty()) {
            throw new InvalidCredentialsException("Имя пользователя не может быть пустым");
        }

        username = username.trim().toLowerCase();
        User user = usersByUsername.get(username);

        if (user == null) {
            throw new UserNotFoundException("Пользователь с именем '" + username + "' не найден");
        }

        if (!user.checkPassword(password)) {
            throw new InvalidCredentialsException("Неверный пароль");
        }

        return user;
    }

    public void saveToJson() throws IOException {
        List<User> users = new ArrayList<>(usersByUsername.values());
        objectMapper.writerWithDefaultPrettyPrinter()
                .writeValue(new File(jsonStorageFile), users);
        System.out.println("Данные пользователей сохранены в JSON файл: " + jsonStorageFile);
    }

    public void loadFromJson() throws IOException {
        File file = new File(jsonStorageFile);
        if (!file.exists() || file.length() == 0) {
            System.out.println("JSON файл пользователей не существует или пуст. Начинаем с пустого хранилища.");
            return;
        }

        CollectionType listType = objectMapper.getTypeFactory()
                .constructCollectionType(List.class, User.class);
        
        List<User> users = objectMapper.readValue(file, listType);
        
        usersByUsername.clear();
        
        for (User user : users) {
            usersByUsername.put(user.getUsername().toLowerCase(), user);
        }
        
        System.out.println("Загружено " + usersByUsername.size() + " пользователей из JSON файла: " + jsonStorageFile);
    }

    private void autoSave() {
        try {
            saveToJson();
        } catch (IOException e) {
            System.err.println("Ошибка при автоматическом сохранении пользователей в JSON: " + e.getMessage());
        }
    }
}

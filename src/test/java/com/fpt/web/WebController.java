package com.fpt.web;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public class WebController {
    // Lưu trữ tài khoản (Email -> Password) an toàn đa luồng
    private final Map<String, String> userDatabase = new ConcurrentHashMap<>();
    // Lưu trữ danh sách dịch vụ
    private final List<ServiceItem> serviceDatabase = new CopyOnWriteArrayList<>();
    private final AtomicInteger idGenerator = new AtomicInteger(1);

    public WebController() {
        // Khởi tạo sẵn 1 tài khoản mặc định để test đăng nhập độc lập
        userDatabase.put("admin@fpt.edu.vn", "123456");
    }

    // Kiểm tra quy tắc nghiệp vụ đăng ký
    public boolean isValidRegistration(String email, String password) {
        if (email == null || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            return false;
        }
        if (password == null || password.length() < 6) {
            return false;
        }
        return !userDatabase.containsKey(email);
    }

    public boolean registerUser(String email, String password) {
        if (!isValidRegistration(email, password)) {
            return false;
        }
        userDatabase.put(email, password);
        return true;
    }

    public boolean authenticate(String email, String password) {
        if (email == null || password == null) {
            return false;
        }
        return password.equals(userDatabase.get(email));
    }

    public boolean isValidService(String name, double price) {
        return name != null && !name.trim().isEmpty() && price > 0;
    }

    // CRUD: Create
    public boolean addService(String name, double price) {
        if (!isValidService(name, price)) {
            return false;
        }
        serviceDatabase.add(new ServiceItem(idGenerator.getAndIncrement(), name.trim(), price));
        return true;
    }

    // CRUD: Read
    public List<ServiceItem> getAllServices() {
        return serviceDatabase;
    }

    public ServiceItem getServiceById(int id) {
        for (ServiceItem item : serviceDatabase) {
            if (item.getId() == id) {
                return item;
            }
        }
        return null;
    }

    // CRUD: Update
    public boolean updateService(int id, String newName, double newPrice) {
        if (!isValidService(newName, newPrice)) {
            return false;
        }
        ServiceItem item = getServiceById(id);
        if (item != null) {
            item.setName(newName.trim());
            item.setPrice(newPrice);
            return true;
        }
        return false;
    }

    // CRUD: Delete
    public boolean deleteService(int id) {
        return serviceDatabase.removeIf(item -> item.getId() == id);
    }
}
INSERT INTO customers (name, lastname, email, phone, created_at, updated_at)
SELECT v.name, v.lastname, v.email, v.phone, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM (VALUES
    ('Andrés', 'Guzmán', 'andres.guzman@example.com', '555-0101'),
    ('María', 'López', 'maria.lopez@example.com', '555-0102'),
    ('Carlos', 'Pérez', 'carlos.perez@example.com', '555-0103'),
    ('Ana', 'Gómez', 'ana.gomez@example.com', '555-0104'),
    ('John', 'Doe', 'john.doe@example.com', '555-0105'),
    ('Jane', 'Roe', 'jane.roe@example.com', '555-0106'),
    ('Laura', 'Martínez', 'laura.martinez@example.com', '555-0107'),
    ('David', 'Fernández', 'david.fernandez@example.com', '555-0108'),
    ('Sofía', 'Ramírez', 'sofia.ramirez@example.com', '555-0109'),
    ('Diego', 'Torres', 'diego.torres@example.com', '555-0110')
) AS v(name, lastname, email, phone)
WHERE NOT EXISTS (SELECT 1 FROM customers);

-- Usuarios iniciales (passwords: admin123, user123)
INSERT INTO users (name, email, password, created_at, updated_at)
SELECT v.name, v.email, v.password, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM (VALUES
    ('Admin User', 'admin@example.com', '$2a$10$sJyRAQA64B9tvbhW6Zh.iOQL3/ARy.KMw.SkinZRmerVGNJfhVlci'),
    ('Standard User', 'user@example.com', '$2a$10$9RR4uC76Dy5fkAKAiUcV6OOG7oOgWpa5ir16WUBRouN4VVGERZbsu')
) AS v(name, email, password)
WHERE NOT EXISTS (SELECT 1 FROM users);

-- Roles de usuarios
INSERT INTO user_roles (user_id, role)
SELECT u.id, v.role
FROM (VALUES
    ('admin@example.com', 'ROLE_ADMIN'),
    ('admin@example.com', 'ROLE_USER'),
    ('user@example.com', 'ROLE_USER')
) AS v(email, role)
JOIN users u ON u.email = v.email
WHERE NOT EXISTS (SELECT 1 FROM user_roles);

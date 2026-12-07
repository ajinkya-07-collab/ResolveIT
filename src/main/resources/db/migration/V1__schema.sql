CREATE TABLE users (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, full_name VARCHAR(120) NOT NULL, email VARCHAR(254) NOT NULL UNIQUE,
 password_hash VARCHAR(100) NOT NULL, role VARCHAR(20) NOT NULL, department VARCHAR(120),
 phone VARCHAR(32), specialization VARCHAR(120), active BOOLEAN NOT NULL, available BOOLEAN NOT NULL,
 created_at TIMESTAMP(6) NOT NULL, updated_at TIMESTAMP(6) NOT NULL
);
CREATE TABLE categories (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(120) NOT NULL UNIQUE,
 description VARCHAR(500), active BOOLEAN NOT NULL, created_at TIMESTAMP(6) NOT NULL
);
CREATE TABLE tickets (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, ticket_number VARCHAR(40) UNIQUE,
 title VARCHAR(160) NOT NULL, description VARCHAR(4000) NOT NULL, category_name VARCHAR(120) NOT NULL,
 category_id BIGINT NOT NULL, priority VARCHAR(20) NOT NULL, status VARCHAR(20) NOT NULL,
 employee_id BIGINT NOT NULL, engineer_id BIGINT,
 resolution_notes VARCHAR(4000), sla_deadline TIMESTAMP(6) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL, updated_at TIMESTAMP(6) NOT NULL,
 assigned_at TIMESTAMP(6) NULL, resolved_at TIMESTAMP(6) NULL, closed_at TIMESTAMP(6) NULL, version BIGINT NOT NULL,
 CONSTRAINT fk_ticket_category FOREIGN KEY(category_id) REFERENCES categories(id),
 CONSTRAINT fk_ticket_employee FOREIGN KEY(employee_id) REFERENCES users(id),
 CONSTRAINT fk_ticket_engineer FOREIGN KEY(engineer_id) REFERENCES users(id)
);
CREATE INDEX idx_ticket_status ON tickets(status);
CREATE INDEX idx_ticket_employee ON tickets(employee_id, created_at);
CREATE INDEX idx_ticket_engineer ON tickets(engineer_id, created_at);
CREATE INDEX idx_ticket_created ON tickets(created_at);
CREATE TABLE ticket_comments (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, ticket_id BIGINT NOT NULL, user_id BIGINT NOT NULL,
 comment VARCHAR(4000) NOT NULL, created_at TIMESTAMP(6) NOT NULL,
 FOREIGN KEY(ticket_id) REFERENCES tickets(id), FOREIGN KEY(user_id) REFERENCES users(id)
);
CREATE TABLE ticket_activity (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, ticket_id BIGINT NOT NULL, performed_by_id BIGINT NOT NULL,
 action VARCHAR(40) NOT NULL, old_value VARCHAR(255), new_value VARCHAR(255), description VARCHAR(4000),
 created_at TIMESTAMP(6) NOT NULL,
 FOREIGN KEY(ticket_id) REFERENCES tickets(id), FOREIGN KEY(performed_by_id) REFERENCES users(id)
);
CREATE TABLE feedback (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, ticket_id BIGINT NOT NULL UNIQUE, employee_id BIGINT NOT NULL,
 rating INT NOT NULL CHECK(rating BETWEEN 1 AND 5), message VARCHAR(2000), created_at TIMESTAMP(6) NOT NULL,
 FOREIGN KEY(ticket_id) REFERENCES tickets(id), FOREIGN KEY(employee_id) REFERENCES users(id)
);
CREATE TABLE notifications (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, ticket_id BIGINT NOT NULL,
 message VARCHAR(255) NOT NULL, is_read BOOLEAN NOT NULL, created_at TIMESTAMP(6) NOT NULL,
 FOREIGN KEY(user_id) REFERENCES users(id), FOREIGN KEY(ticket_id) REFERENCES tickets(id)
);
CREATE INDEX idx_notifications_user ON notifications(user_id, id);

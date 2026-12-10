CREATE TABLE fitness_plans (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE workout_days (
    id UUID PRIMARY KEY,
    plan_id UUID NOT NULL REFERENCES fitness_plans(id) ON DELETE CASCADE,
    day_of_week INT NOT NULL CHECK (day_of_week BETWEEN 0 AND 6),
    name VARCHAR(100),
    notes TEXT,
    display_order INT NOT NULL DEFAULT 0
);

CREATE TABLE exercises (
    id UUID PRIMARY KEY,
    workout_day_id UUID NOT NULL REFERENCES workout_days(id) ON DELETE CASCADE,
    name VARCHAR(200) NOT NULL,
    sets INT NOT NULL,
    reps VARCHAR(50) NOT NULL,
    weight_kg DECIMAL(6,2),
    rest_seconds INT,
    notes TEXT,
    display_order INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_fitness_plans_user_id ON fitness_plans(user_id);
CREATE INDEX idx_workout_days_plan_id ON workout_days(plan_id);
CREATE INDEX idx_exercises_workout_day_id ON exercises(workout_day_id);
package util.observer;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for objects that notify observers about their changes.
 */
public abstract class Observable {
    private final List<Observer> observers = new ArrayList<>();

    /**
     * Registers an observer.
     *
     * @param observer the observer to add
     */
    public void addObserver(Observer observer) {
        observers.add(observer);
    }

    /**
     * Calls update on every registered observer.
     */
    protected void notifyObservers() {
        observers.forEach(Observer::update);
    }
}

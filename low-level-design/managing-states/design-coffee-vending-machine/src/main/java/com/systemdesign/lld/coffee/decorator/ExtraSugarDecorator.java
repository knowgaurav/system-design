package com.systemdesign.lld.coffee.decorator;

import com.systemdesign.lld.coffee.extensions.Recipe;
import com.systemdesign.lld.coffee.templatemethod.Coffee;

import java.util.Map;

public final class ExtraSugarDecorator extends CoffeeDecorator {
    public ExtraSugarDecorator(Coffee base) {
        super(base);
    }

    protected Recipe addition() {
        return new Recipe("Sugar", 10, Map.of("sugar", 1));
    }
}

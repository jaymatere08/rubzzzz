package com.rubiks.solver.web;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Values every page needs: a timestamp that busts the browser cache for CSS/JS. */
@ControllerAdvice
public class GlobalModel {

    @ModelAttribute("cacheBust")
    public long cacheBust() {
        return System.currentTimeMillis() / 1000;
    }
}

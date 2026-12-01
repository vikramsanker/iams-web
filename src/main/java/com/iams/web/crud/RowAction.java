package com.iams.web.crud;

/** An extra link shown on each row of a list page, at {basePath}/{id}/{suffix}. */
public record RowAction(String label, String suffix) {}

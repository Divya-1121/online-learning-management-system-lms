package com.lms;

/** Roles that drive authorization (see {@code @PreAuthorize} in {@link ApiController}). */
enum Role { ADMIN, INSTRUCTOR, STUDENT }

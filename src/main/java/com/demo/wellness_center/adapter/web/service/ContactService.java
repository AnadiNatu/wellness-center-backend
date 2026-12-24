package com.demo.wellness_center.adapter.web.service;

import com.demo.wellness_center.adapter.web.dto.ActivityLogDto;
import com.demo.wellness_center.adapter.web.dto.AuthDto;

public interface ContactService {

    public AuthDto.MessageResponse submit(ActivityLogDto.ContactRequest r, String ip);

}
// src/components/WhatsAppButton.js
import React from 'react';
import { Button, IconButton, Tooltip } from '@mui/material';
import WhatsAppIcon from '@mui/icons-material/WhatsApp';

import { waLink } from '../whatsapp';

/**
 * Opens WhatsApp with the message ready. Renders nothing at all when the
 * number is unusable - an action that cannot work is worse than no action,
 * and a greyed-out button invites a click and a shrug.
 */
export default function WhatsAppButton({
  phone,
  text,
  label = 'וואטסאפ',
  icon = false,
  size = 'small',
  onClick,
  ...rest
}) {
  const href = waLink(phone, text);
  if (!href) return null;

  const shared = {
    component: 'a',
    href,
    target: '_blank',
    rel: 'noopener noreferrer',
    // Keeps the row underneath from reacting, and still lets a caller be told
    // the message was opened - a bulk send counts on that.
    onClick: (clickEvent) => {
      clickEvent.stopPropagation();
      onClick?.(clickEvent);
    },
    ...rest,
  };

  if (icon) {
    return (
      <Tooltip title={label}>
        <IconButton size={size} {...shared}>
          <WhatsAppIcon fontSize="small" />
        </IconButton>
      </Tooltip>
    );
  }

  return (
    <Button size={size} variant="outlined" startIcon={<WhatsAppIcon />} {...shared}>
      {label}
    </Button>
  );
}

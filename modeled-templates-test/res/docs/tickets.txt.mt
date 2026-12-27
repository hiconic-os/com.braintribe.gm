Tickets for ${input.name}
#{Date formatting uses modeled defaults for locale/zone unless overridden}
Published: ${input.publishedAt.format("yyyy-MM-dd")}

%(foreach (const tier of input.ticketTiers))
#{tier is typed as TicketTier inside the loop}
- ${tier.name}: ${tier.price.format("0.00")} EUR
  Available until ${tier.availableUntil.format("yyyy-MM-dd")}
  %(if(tier.includesWorkshop))
  includes workshops
  %(else)
  conference talks only
  %(end)
%(end)

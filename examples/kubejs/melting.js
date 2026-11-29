// Typed melting recipes via KubeJS. Put this in kubejs/server_scripts/.
// Signature: melting(input, output, processing_time, heat_requirement)
// input/output may be a single value or a list; heat is none / heated / superheated.
ServerEvents.recipes(event => {
  event.recipes.createpoweredsmelting.melting(
    'minecraft:iron_pickaxe',
    Fluid.of('createpoweredsmelting:molten_iron', 410),
    240,
    'heated'
  )

  // A compound item that yields several metals in one operation.
  event.recipes.createpoweredsmelting.melting(
    'create:smart_fluid_pipe',
    [
      Fluid.of('createpoweredsmelting:molten_brass', 136),
      Fluid.of('createpoweredsmelting:molten_iron', 136),
      Fluid.of('createpoweredsmelting:molten_copper', 102)
    ],
    240,
    'heated'
  )
})
